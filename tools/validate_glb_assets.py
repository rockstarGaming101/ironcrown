#!/usr/bin/env python3
"""Offline structural validator for Iron Crown's animated GLB library."""
import json, math, os, struct, sys
from pathlib import Path

ROOT = Path(__file__).resolve().parents[1] / 'app' / 'src' / 'main' / 'assets' / 'iron_crown_models'
MAGIC, JSON_CHUNK, BIN_CHUNK = 0x46546C67, 0x4E4F534A, 0x004E4942

def load_glb(path):
    data = path.read_bytes()
    if len(data) < 20: raise ValueError('file too small')
    magic, version, declared = struct.unpack_from('<III', data, 0)
    if (magic, version, declared) != (MAGIC, 2, len(data)): raise ValueError('invalid GLB header')
    off, doc, binary = 12, None, None
    while off + 8 <= len(data):
        size, kind = struct.unpack_from('<II', data, off); off += 8
        if size > len(data) - off: raise ValueError('chunk exceeds file')
        chunk = data[off:off+size]
        if kind == JSON_CHUNK: doc = json.loads(chunk.rstrip(b'\0 \r\n\t').decode('utf-8'))
        elif kind == BIN_CHUNK: binary = chunk
        off += size
    if doc is None or binary is None: raise ValueError('missing JSON/BIN chunk')
    return doc, binary

def accessor_values(doc, binary, index):
    a = doc['accessors'][index]; view = doc['bufferViews'][a['bufferView']]
    comps = {'SCALAR':1,'VEC2':2,'VEC3':3,'VEC4':4,'MAT4':16}[a['type']]
    ctype = a['componentType']; fmt,size = {5121:('B',1),5123:('H',2),5125:('I',4),5126:('f',4)}[ctype]
    stride = view.get('byteStride', comps*size)
    start = view.get('byteOffset',0) + a.get('byteOffset',0)
    vals=[]
    for i in range(a['count']):
        vals.extend(struct.unpack_from('<'+fmt*comps, binary, start+i*stride))
    return a, vals

def validate(path):
    doc, binary = load_glb(path)
    skins = doc.get('skins', [])
    animations = doc.get('animations', [])
    if not skins: raise ValueError('no skin')
    if not animations: raise ValueError('no animations')
    skin_count = len(skins[0].get('joints', []))
    if not 1 <= skin_count <= 128: raise ValueError(f'invalid joint count {skin_count}')
    nodes = doc.get('nodes', [])
    skinned_nodes = [n for n in nodes if 'mesh' in n and 'skin' in n]
    if not skinned_nodes: raise ValueError('no skinned mesh nodes')
    prim_count = 0
    for node in skinned_nodes:
        mesh = doc['meshes'][node['mesh']]
        for prim in mesh.get('primitives', []):
            attrs = prim['attributes']
            if not all(k in attrs for k in ('POSITION','JOINTS_0','WEIGHTS_0')):
                raise ValueError('skinned primitive missing POSITION/JOINTS_0/WEIGHTS_0')
            pa, positions = accessor_values(doc,binary,attrs['POSITION'])
            ja, joints = accessor_values(doc,binary,attrs['JOINTS_0'])
            wa, weights = accessor_values(doc,binary,attrs['WEIGHTS_0'])
            if pa['count'] != ja['count'] or pa['count'] != wa['count']:
                raise ValueError('vertex attribute count mismatch')
            if len(joints) != len(weights): raise ValueError('joint/weight width mismatch')
            for v in range(pa['count']):
                js = joints[v*4:v*4+4]; ws = weights[v*4:v*4+4]
                if any(j < 0 or j >= skin_count for j in js): raise ValueError('joint index out of range')
                if any((not math.isfinite(w)) or w < -1e-5 for w in ws): raise ValueError('invalid skin weight')
                total = sum(ws)
                if not 0.985 <= total <= 1.015: raise ValueError(f'weights not normalized: {total}')
            if 'indices' in prim:
                ia, inds = accessor_values(doc,binary,prim['indices'])
                if any(i >= pa['count'] for i in inds): raise ValueError('index out of range')
                if len(inds)%3: raise ValueError('triangle index count not divisible by three')
            prim_count += 1
    names = [a.get('name','') for a in animations]
    if len(names) != len(set(names)): raise ValueError('duplicate animation names')
    for anim in animations:
        for channel in anim.get('channels',[]):
            if channel['target'].get('node',-1) >= len(nodes): raise ValueError('animation target node out of range')
            sampler = anim['samplers'][channel['sampler']]
            if sampler['input'] >= len(doc['accessors']) or sampler['output'] >= len(doc['accessors']): raise ValueError('animation accessor out of range')
    return skin_count, len(animations), prim_count

def main():
    files = sorted(list((ROOT/'characters').glob('*.glb')) + list((ROOT/'horses').glob('*.glb')))
    if not files: raise SystemExit('No character/horse GLBs found')
    failures=[]; clips=0; prims=0; min_joints=999; max_joints=0
    for f in files:
        try:
            joints, nclips, nprims = validate(f)
            clips += nclips; prims += nprims; min_joints=min(min_joints,joints); max_joints=max(max_joints,joints)
        except Exception as exc: failures.append(f'{f.name}: {exc}')
    print(f'Animated GLB assets: {len(files)}')
    print(f'Validated skinned primitives: {prims}; animation clips: {clips}; joint range: {min_joints}-{max_joints}')
    if failures:
        print('\n'.join(failures)); raise SystemExit(1)
    print('PASS: all character and horse GLBs passed structural skin/animation checks')

if __name__ == '__main__': main()
