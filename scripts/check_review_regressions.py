#!/usr/bin/env python3
import pathlib, sys

errors = []
root = pathlib.Path('src/main/java/me/desht/modularrouters')
render_types = (root / 'client/render/ModRenderTypes.java').read_text()
if 'BLOCK_HILIGHT_FACE' not in render_types or 'DefaultVertexFormat.POSITION_COLOR,' not in render_types:
    errors.append('BLOCK_HILIGHT_FACE does not use POSITION_COLOR vertex format')
if 'RenderStateShard.POSITION_COLOR_SHADER' not in render_types:
    errors.append('BLOCK_HILIGHT_FACE does not use POSITION_COLOR shader')
face_decl = render_types.split('public static final RenderType BLOCK_HILIGHT_FACE', 1)[1].split(');', 1)[0]
if 'POSITION_COLOR_NORMAL' in face_decl:
    errors.append('BLOCK_HILIGHT_FACE still uses POSITION_COLOR_NORMAL')

for rel in ['client/render/area/ModuleTargetRenderer.java', 'client/render/blockentity/ModularRouterBER.java']:
    text = (root / rel).read_text()
    if 'BLOCK_HILIGHT_FACE' in text:
        if rel.endswith('ModuleTargetRenderer.java'):
            face_section = text.split('getBuffer(ModRenderTypes.BLOCK_HILIGHT_FACE)', 1)[1].split('endBatch(ModRenderTypes.BLOCK_HILIGHT_FACE)', 1)[0]
        else:
            face_section = text.split('private void addVertices', 1)[1].split('\n    }', 1)[0]
        if '.setNormal(' in face_section:
            errors.append(f'{rel} still writes normals for POSITION_COLOR face quads')

camo_model = (root / 'client/model/CamouflagingModel.java').read_text()
if 'getBlockEntityRenderData(pos)' not in camo_model:
    errors.append('CamouflagingModel does not use thread-safe render data')
if 'return baseModel.usesBlockLight();' not in camo_model:
    errors.append('CamouflagingModel does not delegate usesBlockLight')
for rel in ['block/tile/ModularRouterBlockEntity.java', 'block/tile/TemplateFrameBlockEntity.java']:
    text = (root / rel).read_text()
    if 'RenderDataBlockEntity' not in text or 'getRenderData()' not in text or 'volatile BlockState camouflage' not in text:
        errors.append(f'{rel} missing volatile render-data implementation')

if errors:
    print('review static regressions: FAIL')
    for error in errors:
        print('- ' + error)
    sys.exit(1)
print('review static regressions: PASS')
