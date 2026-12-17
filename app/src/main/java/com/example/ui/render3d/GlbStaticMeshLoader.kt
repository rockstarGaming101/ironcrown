package com.example.ui.render3d

import android.content.Context
import org.json.JSONObject
import java.nio.ByteBuffer
import java.nio.ByteOrder

/**
 * Minimal, allocation-bounded glTF 2.0 binary (.glb) static-mesh importer for the
 * existing GLES30 renderer. Supports triangle primitives with POSITION, NORMAL,
 * TEXCOORD_0 and optional unsigned indices. Skins/animations are intentionally
 * left to the skeletal renderer and are not silently treated as static animation.
 * Must be called on the GL render thread because uploadStaticFloatBuffer uses GLES.
 */
object GlbStaticMeshLoader {
    private const val GLB_MAGIC = 0x46546C67
    private const val JSON_CHUNK = 0x4E4F534A
    private const val BIN_CHUNK = 0x004E4942
    private const val MAX_FILE_BYTES = 32 * 1024 * 1024
    private const val MAX_VERTICES = 1_000_000
    private const val FLOATS_PER_VERTEX = 12

    data class LoadedMesh(val handle: MeshHandle, val vertexCount: Int, val hasSkin: Boolean)

    fun load(context: Context, assetPath: String): LoadedMesh {
        val bytes = context.assets.open(assetPath).use { input ->
            val out = input.readBytes()
            require(out.size in 20..MAX_FILE_BYTES) { "GLB size out of supported range: ${out.size}" }
            out
        }
        val source = ByteBuffer.wrap(bytes).order(ByteOrder.LITTLE_ENDIAN)
        require(source.int == GLB_MAGIC) { "Not a GLB 2.0 file: $assetPath" }
        require(source.int == 2) { "Only GLB version 2 is supported: $assetPath" }
        val declaredLength = source.int
        require(declaredLength == bytes.size) { "GLB length mismatch: $assetPath" }

        var json: JSONObject? = null
        var binary: ByteBuffer? = null
        while (source.remaining() >= 8) {
            val length = source.int
            val type = source.int
            require(length >= 0 && length <= source.remaining()) { "Invalid GLB chunk length" }
            val chunk = source.slice().order(ByteOrder.LITTLE_ENDIAN)
            chunk.limit(length)
            when (type) {
                JSON_CHUNK -> {
                    val data = ByteArray(length)
                    chunk.get(data)
                    json = JSONObject(String(data, Charsets.UTF_8).trimEnd('\u0000', ' ', '\n', '\r', '\t'))
                }
                BIN_CHUNK -> binary = chunk.asReadOnlyBuffer().order(ByteOrder.LITTLE_ENDIAN)
            }
            source.position(source.position() + length)
        }
        val root = requireNotNull(json) { "GLB has no JSON chunk" }
        val bin = requireNotNull(binary) { "GLB has no embedded BIN chunk" }
        val bufferViews = root.getJSONArray("bufferViews")
        val accessors = root.getJSONArray("accessors")
        val meshes = root.getJSONArray("meshes")
        val output = ArrayList<Float>(minOf(65_536, MAX_VERTICES) * FLOATS_PER_VERTEX)
        var hasSkin = root.optJSONArray("skins")?.length()?.let { it > 0 } ?: false

        fun accessor(index: Int): Pair<JSONObject, JSONObject> {
            val a = accessors.getJSONObject(index)
            val view = bufferViews.getJSONObject(a.getInt("bufferView"))
            return a to view
        }
        fun readFloatAccessor(index: Int, expectedComponents: Int): FloatArray {
            val (a, view) = accessor(index)
            require(a.getInt("componentType") == 5126) { "Expected FLOAT accessor" }
            val components = componentCount(a.getString("type"))
            require(components == expectedComponents) { "Unexpected accessor component count" }
            val count = a.getInt("count")
            require(count in 1..MAX_VERTICES) { "Accessor vertex count out of range" }
            val stride = view.optInt("byteStride", components * 4)
            val start = view.optInt("byteOffset", 0) + a.optInt("byteOffset", 0)
            val result = FloatArray(count * components)
            for (v in 0 until count) for (c in 0 until components) {
                val offset = start + v * stride + c * 4
                require(offset >= 0 && offset + 4 <= bin.limit()) { "Accessor exceeds GLB binary chunk" }
                result[v * components + c] = bin.getFloat(offset)
            }
            return result
        }
        fun readIndices(index: Int, vertexCount: Int): IntArray {
            val (a, view) = accessor(index)
            val componentType = a.getInt("componentType")
            require(componentType == 5121 || componentType == 5123 || componentType == 5125) { "Unsupported index type" }
            val size = when (componentType) { 5121 -> 1; 5123 -> 2; else -> 4 }
            val count = a.getInt("count")
            require(count in 3..(MAX_VERTICES * 6)) { "Index count out of range" }
            val stride = view.optInt("byteStride", size)
            val start = view.optInt("byteOffset", 0) + a.optInt("byteOffset", 0)
            return IntArray(count) { i ->
                val off = start + i * stride
                require(off >= 0 && off + size <= bin.limit()) { "Index accessor exceeds BIN chunk" }
                val value = when (size) {
                    1 -> bin.get(off).toInt() and 0xff
                    2 -> bin.getShort(off).toInt() and 0xffff
                    else -> bin.getInt(off)
                }
                require(value >= 0 && value < vertexCount) { "Index references missing vertex" }
                value
            }
        }

        // Flatten the static node hierarchy into the renderer's common vertex format.
        // Skinned nodes are deliberately skipped here; they are handled by the skeletal path.
        val nodeTransforms = buildStaticMeshTransforms(root)
        val meshInstances = nodeTransforms.filter { it.first in 0 until meshes.length() }
        val instances = if (meshInstances.isEmpty()) (0 until meshes.length()).map { it to identityMatrix() }
                       else meshInstances
        for ((meshIndex, transform) in instances) {
            val primitives = meshes.getJSONObject(meshIndex).getJSONArray("primitives")
            for (primitiveIndex in 0 until primitives.length()) {
                val primitive = primitives.getJSONObject(primitiveIndex)
                require(primitive.optInt("mode", 4) == 4) { "Only TRIANGLES primitives are supported" }
                val attrs = primitive.getJSONObject("attributes")
                val positions = readFloatAccessor(attrs.getInt("POSITION"), 3)
                val vertexCount = positions.size / 3
                val uvs = if (attrs.has("TEXCOORD_0")) readFloatAccessor(attrs.getInt("TEXCOORD_0"), 2) else FloatArray(vertexCount * 2)
                val indices = if (primitive.has("indices")) readIndices(primitive.getInt("indices"), vertexCount) else IntArray(vertexCount) { it }
                require(indices.size % 3 == 0) { "Triangle index count must be divisible by three" }
                val normals = if (attrs.has("NORMAL")) readFloatAccessor(attrs.getInt("NORMAL"), 3) else generateNormals(positions, indices)
                require(output.size.toLong() + indices.size.toLong() * FLOATS_PER_VERTEX <= MAX_VERTICES.toLong() * 6L * FLOATS_PER_VERTEX) { "Combined mesh exceeds safety limit" }
                val baseColor = primitive.optInt("material", 0).let { mat ->
                    val mats = root.optJSONArray("materials")
                    val pbr = if (mats != null && mat in 0 until mats.length()) mats.getJSONObject(mat).optJSONObject("pbrMetallicRoughness") else null
                    val color = pbr?.optJSONArray("baseColorFactor")
                    if (color != null && color.length() >= 3) floatArrayOf(color.getDouble(0).toFloat(), color.getDouble(1).toFloat(), color.getDouble(2).toFloat()) else floatArrayOf(0.72f, 0.70f, 0.64f)
                }
                for (idx in indices) {
                    val k3 = idx * 3; val k2 = idx * 2
                    val x = positions[k3]; val y = positions[k3 + 1]; val z = positions[k3 + 2]
                    val tx = transform[0] * x + transform[4] * y + transform[8] * z + transform[12]
                    val ty = transform[1] * x + transform[5] * y + transform[9] * z + transform[13]
                    val tz = transform[2] * x + transform[6] * y + transform[10] * z + transform[14]
                    val nx = transform[0] * normals[k3] + transform[4] * normals[k3 + 1] + transform[8] * normals[k3 + 2]
                    val ny = transform[1] * normals[k3] + transform[5] * normals[k3 + 1] + transform[9] * normals[k3 + 2]
                    val nz = transform[2] * normals[k3] + transform[6] * normals[k3 + 1] + transform[10] * normals[k3 + 2]
                    val nLen = kotlin.math.sqrt(nx * nx + ny * ny + nz * nz).coerceAtLeast(1e-6f)
                    output.add(tx); output.add(ty); output.add(tz)
                    output.add(nx / nLen); output.add(ny / nLen); output.add(nz / nLen)
                    output.add(uvs[k2]); output.add(uvs[k2 + 1])
                    output.add(baseColor[0]); output.add(baseColor[1]); output.add(baseColor[2]); output.add(PbrMaterialBank.MAT_STONE)
                }
            }
        }
        require(output.isNotEmpty()) { "No triangle mesh data found in $assetPath" }
        val handle = SculptMeshBuilder.uploadMeshArray(output.toFloatArray())
        return LoadedMesh(handle, output.size / FLOATS_PER_VERTEX, hasSkin)
    }



    /** Generate smooth vertex normals for valid triangle primitives that omit NORMAL. */
    private fun generateNormals(positions: FloatArray, indices: IntArray): FloatArray {
        val normals = FloatArray(positions.size)
        var i = 0
        while (i + 2 < indices.size) {
            val a = indices[i] * 3
            val b = indices[i + 1] * 3
            val c = indices[i + 2] * 3
            val abx = positions[b] - positions[a]
            val aby = positions[b + 1] - positions[a + 1]
            val abz = positions[b + 2] - positions[a + 2]
            val acx = positions[c] - positions[a]
            val acy = positions[c + 1] - positions[a + 1]
            val acz = positions[c + 2] - positions[a + 2]
            val nx = aby * acz - abz * acy
            val ny = abz * acx - abx * acz
            val nz = abx * acy - aby * acx
            for (base in intArrayOf(a, b, c)) {
                normals[base] += nx
                normals[base + 1] += ny
                normals[base + 2] += nz
            }
            i += 3
        }
        var v = 0
        while (v < normals.size) {
            val length = kotlin.math.sqrt(normals[v] * normals[v] + normals[v + 1] * normals[v + 1] + normals[v + 2] * normals[v + 2]).coerceAtLeast(1e-12f)
            normals[v] /= length; normals[v + 1] /= length; normals[v + 2] /= length
            v += 3
        }
        return normals
    }

    private fun identityMatrix() = FloatArray(16).also { it[0] = 1f; it[5] = 1f; it[10] = 1f; it[15] = 1f }

    /** Returns (mesh index, world matrix) pairs for non-skinned mesh nodes. */
    private fun buildStaticMeshTransforms(root: JSONObject): List<Pair<Int, FloatArray>> {
        val nodes = root.optJSONArray("nodes") ?: return emptyList()
        val result = ArrayList<Pair<Int, FloatArray>>()
        val children = HashSet<Int>()
        for (i in 0 until nodes.length()) {
            val childArray = nodes.getJSONObject(i).optJSONArray("children") ?: continue
            for (j in 0 until childArray.length()) children.add(childArray.getInt(j))
        }
        fun visit(index: Int, parent: FloatArray, depth: Int) {
            require(depth < 128) { "glTF node hierarchy is too deep" }
            val node = nodes.getJSONObject(index)
            val local = nodeMatrix(node)
            val world = multiply(parent, local)
            if (node.has("mesh") && !node.has("skin")) result.add(node.getInt("mesh") to world)
            val kids = node.optJSONArray("children")
            if (kids != null) for (i in 0 until kids.length()) visit(kids.getInt(i), world, depth + 1)
        }
        val identity = identityMatrix()
        for (i in 0 until nodes.length()) if (i !in children) visit(i, identity, 0)
        return result
    }

    private fun nodeMatrix(node: JSONObject): FloatArray {
        val explicit = node.optJSONArray("matrix")
        if (explicit != null && explicit.length() == 16) return FloatArray(16) { explicit.getDouble(it).toFloat() }
        val t = node.optJSONArray("translation")
        val r = node.optJSONArray("rotation")
        val s = node.optJSONArray("scale")
        val tx = t?.optDouble(0, 0.0)?.toFloat() ?: 0f
        val ty = t?.optDouble(1, 0.0)?.toFloat() ?: 0f
        val tz = t?.optDouble(2, 0.0)?.toFloat() ?: 0f
        val qx = r?.optDouble(0, 0.0)?.toFloat() ?: 0f
        val qy = r?.optDouble(1, 0.0)?.toFloat() ?: 0f
        val qz = r?.optDouble(2, 0.0)?.toFloat() ?: 0f
        val qw = r?.optDouble(3, 1.0)?.toFloat() ?: 1f
        val sx = s?.optDouble(0, 1.0)?.toFloat() ?: 1f
        val sy = s?.optDouble(1, 1.0)?.toFloat() ?: 1f
        val sz = s?.optDouble(2, 1.0)?.toFloat() ?: 1f
        val out = identityMatrix()
        out[0] = (1f - 2f * (qy*qy + qz*qz)) * sx
        out[1] = (2f * (qx*qy + qz*qw)) * sx
        out[2] = (2f * (qx*qz - qy*qw)) * sx
        out[4] = (2f * (qx*qy - qz*qw)) * sy
        out[5] = (1f - 2f * (qx*qx + qz*qz)) * sy
        out[6] = (2f * (qy*qz + qx*qw)) * sy
        out[8] = (2f * (qx*qz + qy*qw)) * sz
        out[9] = (2f * (qy*qz - qx*qw)) * sz
        out[10] = (1f - 2f * (qx*qx + qy*qy)) * sz
        out[12] = tx; out[13] = ty; out[14] = tz
        return out
    }

    private fun multiply(a: FloatArray, b: FloatArray): FloatArray {
        val out = FloatArray(16)
        for (c in 0..3) for (r in 0..3) {
            out[c * 4 + r] = a[r] * b[c * 4] + a[4 + r] * b[c * 4 + 1] + a[8 + r] * b[c * 4 + 2] + a[12 + r] * b[c * 4 + 3]
        }
        return out
    }

    private fun componentCount(type: String): Int = when (type) {
        "SCALAR" -> 1; "VEC2" -> 2; "VEC3" -> 3; "VEC4" -> 4; "MAT4" -> 16
        else -> error("Unsupported glTF accessor type: $type")
    }
}
