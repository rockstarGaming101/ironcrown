package com.example.ui.render3d

import android.content.Context
import android.opengl.GLES30
import android.opengl.Matrix
import org.json.JSONArray
import org.json.JSONObject
import java.nio.ByteBuffer
import java.nio.ByteOrder
import java.nio.FloatBuffer
import kotlin.math.max
import kotlin.math.min
import kotlin.math.sqrt

/**
 * Runtime CPU skinning for the project's GLB 2.0 character and horse library.
 * Loads POSITION/NORMAL/TEXCOORD_0/JOINTS_0/WEIGHTS_0, skin inverse-bind
 * matrices and LINEAR/STEP animation channels. Pose evaluation is CPU-side to
 * keep GLES 3.0 compatibility on mid-range Android devices. Call load/sample
 * on the GL thread; use the returned MeshHandle with InstanceBatch.
 */
class GlbSkeletalRuntime private constructor(
    private val nodes: List<Node>,
    private val joints: IntArray,
    private val inverseBind: Array<FloatArray>,
    private val primitives: List<Primitive>,
    private val clips: List<Clip>,
    private val parents: IntArray,
    private val output: FloatArray,
    val mesh: MeshHandle,
    val animationNames: List<String>
) {
    private data class Node(
        val translation: FloatArray,
        val rotation: FloatArray,
        val scale: FloatArray,
        val children: IntArray
    )
    private data class Primitive(
        val node: Int,
        val positions: FloatArray,
        val normals: FloatArray,
        val uvs: FloatArray,
        val joints: IntArray,
        val weights: FloatArray,
        val indices: IntArray,
        val color: FloatArray,
        val materialLayer: Float,
        val deformedPos: FloatArray,
        val deformedNorm: FloatArray
    )
    private data class Track(val node: Int, val path: String, val times: FloatArray, val values: FloatArray, val components: Int, val interpolation: String)
    private data class Clip(val name: String, val duration: Float, val tracks: List<Track>)

    private val localMatrices = Array(nodes.size) { FloatArray(16) }
    private val worldMatrices = Array(nodes.size) { FloatArray(16) }
    private val jointMatrices = Array(joints.size) { FloatArray(16) }
    private val translations = Array(nodes.size) { nodes[it].translation.copyOf() }
    private val rotations = Array(nodes.size) { nodes[it].rotation.copyOf() }
    private val scales = Array(nodes.size) { nodes[it].scale.copyOf() }
    private val qScratch = Array(nodes.size) { FloatArray(16) }
    private val trsScratch = Array(nodes.size) { FloatArray(16) }
    private val rotatedScratch = Array(nodes.size) { FloatArray(16) }
    private val visitingScratch = BooleanArray(nodes.size)
    private val doneScratch = BooleanArray(nodes.size)
    private val directBuffer: FloatBuffer = ByteBuffer.allocateDirect(output.size * 4).order(ByteOrder.nativeOrder()).asFloatBuffer()

    /** Sample a named clip at seconds (loops by default) and update the GPU mesh. */
    fun sample(name: String, seconds: Float, loop: Boolean = true) {
        val clip = clips.firstOrNull { it.name.equals(name, true) } ?: clips.firstOrNull() ?: return
        for (i in nodes.indices) {
            System.arraycopy(nodes[i].translation, 0, translations[i], 0, 3)
            System.arraycopy(nodes[i].rotation, 0, rotations[i], 0, 4)
            System.arraycopy(nodes[i].scale, 0, scales[i], 0, 3)
        }
        val t = if (loop && clip.duration > 0f) ((seconds % clip.duration) + clip.duration) % clip.duration else seconds.coerceIn(0f, clip.duration)
        for (track in clip.tracks) applyTrack(track, t)
        for (i in nodes.indices) {
            Matrix.setIdentityM(localMatrices[i], 0)
            val q = rotations[i]
            val qMatrix = qScratch[i]
            quaternionMatrix(q, qMatrix)
            val trs = trsScratch[i]
            Matrix.setIdentityM(trs, 0)
            Matrix.translateM(trs, 0, translations[i][0], translations[i][1], translations[i][2])
            val translatedRotated = rotatedScratch[i]
            Matrix.multiplyMM(translatedRotated, 0, trs, 0, qMatrix, 0)
            Matrix.scaleM(translatedRotated, 0, scales[i][0], scales[i][1], scales[i][2])
            System.arraycopy(translatedRotated, 0, localMatrices[i], 0, 16)
        }
        java.util.Arrays.fill(visitingScratch, false)
        java.util.Arrays.fill(doneScratch, false)
        val visiting = visitingScratch
        val done = doneScratch
        fun world(index: Int) {
            if (done[index]) return
            if (visiting[index]) { System.arraycopy(localMatrices[index], 0, worldMatrices[index], 0, 16); done[index] = true; return }
            visiting[index] = true
            val parent = parents[index]
            if (parent >= 0) {
                world(parent)
                Matrix.multiplyMM(worldMatrices[index], 0, worldMatrices[parent], 0, localMatrices[index], 0)
            } else System.arraycopy(localMatrices[index], 0, worldMatrices[index], 0, 16)
            visiting[index] = false; done[index] = true
        }
        for (i in nodes.indices) world(i)
        for (j in joints.indices) Matrix.multiplyMM(jointMatrices[j], 0, worldMatrices[joints[j]], 0, inverseBind[j], 0)
        skinInto(output)
        if (mesh.vboId != 0) {
            directBuffer.clear(); directBuffer.put(output); directBuffer.position(0)
            GLES30.glBindBuffer(GLES30.GL_ARRAY_BUFFER, mesh.vboId)
            GLES30.glBufferSubData(GLES30.GL_ARRAY_BUFFER, 0, output.size * 4, directBuffer)
            GLES30.glBindBuffer(GLES30.GL_ARRAY_BUFFER, 0)
        }
    }

    private fun applyTrack(track: Track, time: Float) {
        val n = track.times.size
        if (n == 0 || track.node !in nodes.indices) return
        var a = 0
        while (a < n - 1 && track.times[a + 1] < time) a++
        val b = min(a + 1, n - 1)
        val t0 = track.times[a]; val t1 = track.times[b]
        val f = if (track.interpolation == "STEP" || t1 <= t0) 0f else ((time - t0) / (t1 - t0)).coerceIn(0f, 1f)
        val base = track.node
        when (track.path) {
            "translation" -> for (c in 0..2) translations[base][c] = lerp(track.values[a * 3 + c], track.values[b * 3 + c], f)
            "scale" -> for (c in 0..2) scales[base][c] = lerp(track.values[a * 3 + c], track.values[b * 3 + c], f)
            "rotation" -> slerp(track.values, a * 4, b * 4, f, rotations[base])
        }
    }

    private fun skinInto(out: FloatArray) {
        var cursor = 0
        for (p in primitives) {
            val vertexCount = p.positions.size / 3
            val skinnedPos = p.deformedPos
            val skinnedNorm = p.deformedNorm
            for (v in 0 until vertexCount) {
                val px = p.positions[v * 3]; val py = p.positions[v * 3 + 1]; val pz = p.positions[v * 3 + 2]
                val nx = p.normals[v * 3]; val ny = p.normals[v * 3 + 1]; val nz = p.normals[v * 3 + 2]
                var ox = 0f; var oy = 0f; var oz = 0f; var onx = 0f; var ony = 0f; var onz = 0f; var sum = 0f
                for (k in 0..3) {
                    val w = p.weights[v * 4 + k]
                    val ji = p.joints[v * 4 + k]
                    if (w <= 0f || ji !in jointMatrices.indices) continue
                    val m = jointMatrices[ji]
                    ox += (m[0] * px + m[4] * py + m[8] * pz + m[12]) * w
                    oy += (m[1] * px + m[5] * py + m[9] * pz + m[13]) * w
                    oz += (m[2] * px + m[6] * py + m[10] * pz + m[14]) * w
                    onx += (m[0] * nx + m[4] * ny + m[8] * nz) * w
                    ony += (m[1] * nx + m[5] * ny + m[9] * nz) * w
                    onz += (m[2] * nx + m[6] * ny + m[10] * nz) * w
                    sum += w
                }
                if (sum < 1e-5f) { ox = px; oy = py; oz = pz; onx = nx; ony = ny; onz = nz }
                val inv = 1f / max(1e-6f, sqrt(onx * onx + ony * ony + onz * onz))
                skinnedPos[v * 3] = ox; skinnedPos[v * 3 + 1] = oy; skinnedPos[v * 3 + 2] = oz
                skinnedNorm[v * 3] = onx * inv; skinnedNorm[v * 3 + 1] = ony * inv; skinnedNorm[v * 3 + 2] = onz * inv
            }
            for (idx in p.indices) {
                val v3 = idx * 3; val v2 = idx * 2
                out[cursor++] = skinnedPos[v3]; out[cursor++] = skinnedPos[v3 + 1]; out[cursor++] = skinnedPos[v3 + 2]
                out[cursor++] = skinnedNorm[v3]; out[cursor++] = skinnedNorm[v3 + 1]; out[cursor++] = skinnedNorm[v3 + 2]
                out[cursor++] = p.uvs[v2]; out[cursor++] = p.uvs[v2 + 1]
                out[cursor++] = p.color[0]; out[cursor++] = p.color[1]; out[cursor++] = p.color[2]; out[cursor++] = p.materialLayer
            }
        }
    }

    companion object {
        private const val MAGIC = 0x46546C67
        private const val JSON = 0x4E4F534A
        private const val BIN = 0x004E4942
        private const val MAX_BYTES = 32 * 1024 * 1024
        private const val MAX_VERTICES = 250_000

        fun load(context: Context, assetPath: String): GlbSkeletalRuntime {
            val bytes = context.assets.open(assetPath).use { it.readBytes() }
            require(bytes.size in 20..MAX_BYTES) { "Unsupported GLB size: ${bytes.size}" }
            val bb = ByteBuffer.wrap(bytes).order(ByteOrder.LITTLE_ENDIAN)
            require(bb.int == MAGIC && bb.int == 2 && bb.int == bytes.size) { "Invalid GLB 2.0 header" }
            var root: JSONObject? = null; var bin: ByteBuffer? = null
            while (bb.remaining() >= 8) {
                val len = bb.int; val type = bb.int
                require(len >= 0 && len <= bb.remaining()) { "Invalid GLB chunk" }
                val part = bb.slice().order(ByteOrder.LITTLE_ENDIAN); part.limit(len)
                if (type == JSON) { val raw = ByteArray(len); part.get(raw); root = JSONObject(String(raw, Charsets.UTF_8).trimEnd('\u0000', ' ', '\n', '\r', '\t')) }
                if (type == BIN) bin = part.asReadOnlyBuffer().order(ByteOrder.LITTLE_ENDIAN)
                bb.position(bb.position() + len)
            }
            val gltf = requireNotNull(root); val binary = requireNotNull(bin)
            val views = gltf.getJSONArray("bufferViews"); val accessors = gltf.getJSONArray("accessors")
            fun accessorFloats(id: Int, components: Int): FloatArray {
                val a = accessors.getJSONObject(id); val view = views.getJSONObject(a.getInt("bufferView"))
                val comp = a.getInt("componentType"); require(comp == 5126) { "Expected FLOAT accessor" }
                val count = a.getInt("count"); require(count in 1..MAX_VERTICES)
                val stride = view.optInt("byteStride", components * 4); val start = view.optInt("byteOffset", 0) + a.optInt("byteOffset", 0)
                val result = FloatArray(count * components)
                for (i in 0 until count) for (c in 0 until components) { val off = start + i * stride + c * 4; require(off >= 0 && off + 4 <= binary.limit()); result[i * components + c] = binary.getFloat(off) }
                return result
            }
            fun accessorInts(id: Int, components: Int): IntArray {
                val a = accessors.getJSONObject(id); val view = views.getJSONObject(a.getInt("bufferView")); val comp = a.getInt("componentType")
                val size = when (comp) { 5121 -> 1; 5123 -> 2; 5125 -> 4; else -> error("Unsupported integer accessor $comp") }
                val count = a.getInt("count"); require(count in 1..MAX_VERTICES)
                val stride = view.optInt("byteStride", components * size); val start = view.optInt("byteOffset", 0) + a.optInt("byteOffset", 0)
                val result = IntArray(count * components)
                for (i in 0 until count) for (c in 0 until components) { val off = start + i * stride + c * size; require(off >= 0 && off + size <= binary.limit()); result[i * components + c] = when (size) { 1 -> binary.get(off).toInt() and 255; 2 -> binary.getShort(off).toInt() and 65535; else -> binary.getInt(off) } }
                return result
            }
            val nodeJson = gltf.getJSONArray("nodes")
            val nodes = (0 until nodeJson.length()).map { i ->
                val n = nodeJson.getJSONObject(i)
                Node(n.optJSONArray("translation").toFloatArrayOr(floatArrayOf(0f,0f,0f)), n.optJSONArray("rotation").toFloatArrayOr(floatArrayOf(0f,0f,0f,1f)), n.optJSONArray("scale").toFloatArrayOr(floatArrayOf(1f,1f,1f)), n.optJSONArray("children").toIntArrayOr())
            }
            val parents = IntArray(nodes.size) { -1 }
            nodes.forEachIndexed { i, n -> n.children.forEach { if (it in parents.indices) parents[it] = i } }
            val skin = gltf.getJSONArray("skins").getJSONObject(0)
            val joints = skin.getJSONArray("joints").toIntArrayOr()
            require(joints.isNotEmpty() && joints.size <= 128) { "Invalid skin joint count" }
            val ibm = if (skin.has("inverseBindMatrices")) accessorFloats(skin.getInt("inverseBindMatrices"), 16).let { data -> Array(joints.size) { j -> data.copyOfRange(j * 16, j * 16 + 16) } } else Array(joints.size) { FloatArray(16).also { Matrix.setIdentityM(it, 0) } }
            val nodeArray = gltf.getJSONArray("nodes")
            val meshPrimitives = ArrayList<Primitive>()
            val meshes = gltf.getJSONArray("meshes")
            for (ni in 0 until nodeArray.length()) {
                val node = nodeArray.getJSONObject(ni); if (!node.has("mesh") || !node.has("skin")) continue
                val mesh = meshes.getJSONObject(node.getInt("mesh")).getJSONArray("primitives")
                for (pi in 0 until mesh.length()) {
                    val prim = mesh.getJSONObject(pi); val attrs = prim.getJSONObject("attributes")
                    if (!attrs.has("JOINTS_0") || !attrs.has("WEIGHTS_0")) continue
                    val pos = accessorFloats(attrs.getInt("POSITION"), 3); val count = pos.size / 3
                    val normal = if (attrs.has("NORMAL")) accessorFloats(attrs.getInt("NORMAL"), 3) else FloatArray(pos.size).also { for (v in 0 until count) it[v*3+1] = 1f }
                    val uv = if (attrs.has("TEXCOORD_0")) accessorFloats(attrs.getInt("TEXCOORD_0"), 2) else FloatArray(count * 2)
                    val ji = accessorInts(attrs.getInt("JOINTS_0"), 4)
                    val weights = accessorFloats(attrs.getInt("WEIGHTS_0"), 4)
                    val idx = if (prim.has("indices")) accessorInts(prim.getInt("indices"), 1) else IntArray(count) { it }
                    require(idx.size % 3 == 0 && idx.all { it in 0 until count })
                    for (v in 0 until count) { val sum = (0..3).sumOf { weights[v*4+it].toDouble() }.toFloat(); if (sum > 1e-6f) for (k in 0..3) weights[v*4+k] /= sum else { ji[v*4] = 0; weights[v*4] = 1f; for (k in 1..3) weights[v*4+k] = 0f } }
                    val mat = prim.optInt("material", -1); val materials = gltf.optJSONArray("materials")
                    val pbr = if (materials != null && mat in 0 until materials.length()) materials.getJSONObject(mat).optJSONObject("pbrMetallicRoughness") else null
                    val factor = pbr?.optJSONArray("baseColorFactor")
                    val color = if (factor != null && factor.length() >= 3) floatArrayOf(factor.getDouble(0).toFloat(), factor.getDouble(1).toFloat(), factor.getDouble(2).toFloat()) else floatArrayOf(0.72f,0.70f,0.64f)
                    meshPrimitives += Primitive(ni, pos, normal, uv, ji, weights, idx, color, PbrMaterialBank.MAT_STONE, FloatArray(pos.size), FloatArray(normal.size))
                }
            }
            require(meshPrimitives.isNotEmpty()) { "No skinned mesh primitives in $assetPath" }
            val animationJson = gltf.optJSONArray("animations") ?: JSONArray()
            val clips = (0 until animationJson.length()).map { ai ->
                val anim = animationJson.getJSONObject(ai); val samplers = anim.getJSONArray("samplers"); val channels = anim.getJSONArray("channels")
                val tracks = (0 until channels.length()).mapNotNull { ci ->
                    val channel = channels.getJSONObject(ci); val target = channel.getJSONObject("target"); val node = target.optInt("node", -1); val path = target.optString("path", "")
                    if (node !in nodes.indices || path !in listOf("translation", "rotation", "scale")) return@mapNotNull null
                    val sampler = samplers.getJSONObject(channel.getInt("sampler")); val comps = if (path == "rotation") 4 else 3
                    val times = accessorFloats(sampler.getInt("input"), 1); val values = accessorFloats(sampler.getInt("output"), comps)
                    Track(node, path, times, values, comps, sampler.optString("interpolation", "LINEAR"))
                }
                val duration = tracks.flatMap { it.times.asIterable() }.maxOrNull() ?: 0f
                Clip(anim.optString("name", "clip_$ai"), duration, tracks)
            }
            val vertexFloatCount = meshPrimitives.sumOf { it.indices.size.toLong() * 12L }.also { require(it in 1L..12_000_000L) }.toInt()
            val output = FloatArray(vertexFloatCount)
            val placeholder = FloatArray(vertexFloatCount)
            // Bind pose is sampled once before GPU upload.
            val temp = GlbSkeletalRuntime(nodes, joints, ibm, meshPrimitives, clips, parents, placeholder, MeshHandle(0,0,0), clips.map { it.name })
            temp.buildBindPose(output)
            val handle = SculptMeshBuilder.uploadMeshArray(output)
            return GlbSkeletalRuntime(nodes, joints, ibm, meshPrimitives, clips, parents, output, handle, clips.map { it.name }).also { it.sample("idle", 0f) }
        }

        private fun GlbSkeletalRuntime.buildBindPose(out: FloatArray) {
            // Reuse sample's matrix path by evaluating first clip at zero; if no clips, identity pose.
            sample(if (animationNames.contains("idle")) "idle" else animationNames.firstOrNull() ?: "", 0f)
            // The runtime output has already been filled by sample; copy is retained in out.
            System.arraycopy(output, 0, out, 0, min(output.size, out.size))
        }

        private fun JSONArray?.toFloatArrayOr(fallback: FloatArray): FloatArray = if (this == null) fallback else FloatArray(length()) { getDouble(it).toFloat() }
        private fun JSONArray?.toIntArrayOr(): IntArray = if (this == null) IntArray(0) else IntArray(length()) { getInt(it) }
        private fun lerp(a: Float, b: Float, t: Float) = a + (b - a) * t
        private fun quaternionMatrix(q: FloatArray, out: FloatArray) {
            val x=q[0]; val y=q[1]; val z=q[2]; val w=q[3]
            out[0]=1-2*y*y-2*z*z; out[1]=2*x*y+2*z*w; out[2]=2*x*z-2*y*w; out[3]=0f
            out[4]=2*x*y-2*z*w; out[5]=1-2*x*x-2*z*z; out[6]=2*y*z+2*x*w; out[7]=0f
            out[8]=2*x*z+2*y*w; out[9]=2*y*z-2*x*w; out[10]=1-2*x*x-2*y*y; out[11]=0f
            out[12]=0f; out[13]=0f; out[14]=0f; out[15]=1f
        }
        private fun slerp(v: FloatArray, a: Int, b: Int, t: Float, out: FloatArray) {
            var dot = (0..3).sumOf { (v[a+it] * v[b+it]).toDouble() }.toFloat(); val sign = if (dot < 0f) -1f else 1f; dot = kotlin.math.abs(dot).coerceIn(-1f,1f)
            if (dot > 0.9995f) { var len=0f; for (i in 0..3) { out[i]=v[a+i] + (v[b+i]*sign-v[a+i])*t; len+=out[i]*out[i] }; val inv=1f/sqrt(max(len,1e-8f)); for(i in 0..3) out[i]*=inv; return }
            val theta=kotlin.math.acos(dot); val s=kotlin.math.sin(theta); val wa=kotlin.math.sin((1f-t)*theta)/s; val wb=kotlin.math.sin(t*theta)/s*sign
            for(i in 0..3) out[i]=v[a+i]*wa+v[b+i]*wb
        }
    }
}
