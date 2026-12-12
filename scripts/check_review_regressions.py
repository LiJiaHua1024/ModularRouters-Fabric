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



def require(rel, needle, message, base=root):
    text = (base / rel).read_text()
    if needle not in text:
        errors.append(message)

require('client/gui/module/VacuumModuleScreen.java', 'if (xpb == null || ejb == null) return;', 'VacuumModuleScreen missing null guard')
require('client/gui/module/VacuumModuleScreen.java', 'ejb = new EjectButton', 'VacuumModuleScreen button initialization missing')
require('container/ModuleMenu.java', 'cur == augmentHandler.getHolderStack() && cur.getCount() == 1', 'ModuleMenu stillValid lacks identity/count guard')
require('container/ModuleMenu.java', 'getCount() != 1', 'ModuleMenu augment count guard is not exact')
require('util/transfer/RouterFluidStorage.java', 'router.getBufferStorage()', 'RouterFluidStorage does not reuse router buffer storage')
require('integration/jade/RouterComponentProvider.java', 'if (data.isEmpty()) return;', 'Jade provider missing empty-data guard')
require('item/module/IPickaxeUser.java', 'copyWithCount(1)', 'pickaxe module does not copy crafting input')
require('client/gui/module/ModuleScreen.java', 'settings.flags().matchItemTags()', 'ModuleScreen reads wrong item-tag flag')
require('client/gui/module/ModuleScreen.java', 'flushPendingSettings()', 'ModuleScreen missing pending settings flush')
require('util/MFLocator.java', 'router.recompileNeeded(RecompileFlag.MODULES)', 'MFLocator filter update does not recompile router')
require('client/gui/widgets/textfield/IntegerTextField.java', 'NumberFormatException', 'IntegerTextField does not catch malformed input')
require('client/gui/filter/AbstractFilterScreen.java', '!(getFocused() instanceof EditBox)', 'filter screen inventory key can close focused editor')
require('event/MiscEventHandler.java', 'if (stack.getItem() instanceof ModuleItem)', 'module reset augment return is not independent')
require('block/tile/ModularRouterBlockEntity.java', 'compiledModules.clear();', 'router removal does not clear compiled modules')
require('integration/XPCollection.java', 'AVAILABLE.clear();', 'XP detection does not clear stale types')
require('container/Extruder2ModuleMenu.java', 'int count = 0;', 'Extruder2 template count does not use local counter')
require('container/BulkItemFilterMenu.java', 'clickTypeIn != ClickType.QUICK_MOVE', 'Bulk filter still blocks quick-move')
require('client/gui/widgets/textfield/FloatTextField.java', 'Locale.ROOT', 'FloatTextField formatting is locale-sensitive')
require('network/messages/FilterUpdateMessage.java', 'ItemStack updated = original.copy();', 'FilterUpdateMessage does not preserve existing components')
require('container/RouterMenu.java', 'moveItemStackTo(sourceStack, 0, TE_FIRST_SLOT, false)', 'RouterMenu shift-inserts into wrong range')
require('porting/items/ItemHandlerHelper.java', 'player.level().isClientSide', 'giveItemToPlayer missing client guard')
require('util/Scheduler.java', 'this.size = size;', 'Scheduler same-tick overwrite fix missing')
require('porting/config/ModConfigSpec.java', 'resetToDefault', 'corrupt config does not fall back to defaults')
require('config/ConfigHolder.java', 'saveClient()', 'client config save is not split for ModMenu')

main_init = (root / 'ModularRouters.java').read_text()
if 'SERVER_STARTING.register' not in main_init or 'XPCollection.detectXPTypes()' not in main_init:
    errors.append('XP type detection is not deferred to SERVER_STARTING')
if 'clearInteractionBlacklist()' not in main_init or 'Scheduler.server().clear()' not in main_init or 'TickEventHandler.TickCounter = 0' not in main_init:
    errors.append('SERVER_STOPPED cleanup is incomplete')

fluid_util = (root / 'porting/fluids/FluidUtil.java').read_text()
if 'copyWithAmount(fillable)' not in fluid_util or 'src.drain(exact' not in fluid_util and 'fluidSource.drain(exact' not in fluid_util:
    errors.append('FluidUtil missing exact partial-fill drain ordering')
if 'fluid.getBucket()' not in fluid_util:
    errors.append('FluidUtil does not use fluid.getBucket()')
compiled_fluid = (root / 'logic/compiled/CompiledFluidModule.java').read_text()
if 'copyWithAmount(fillable)' not in compiled_fluid or 'src.drain(exact' not in compiled_fluid:
    errors.append('CompiledFluidModule missing exact partial-fill drain ordering')
if 'boolean drained = false;' not in compiled_fluid or 'if (drained)' not in compiled_fluid:
    errors.append('failed fluid pour can still drain router bucket')

fmj = pathlib.Path('src/main/resources/fabric.mod.json').read_text()
if '"jade"' not in fmj or 'JadeIntegration' not in fmj:
    errors.append('main fabric.mod.json missing Jade entrypoint')
recipe = pathlib.Path('src/generated/resources/data/modularrouters/recipe/pickup_delay_augment.json').read_text()
if 'c:slime_balls' not in recipe or 'c:slimeballs' in recipe:
    errors.append('pickup delay recipe uses wrong slime ball tag')
datagen = (root / 'datagen/ModRecipeProvider.java').read_text()
if 'ConventionalItemTags.SLIME_BALLS' not in datagen:
    errors.append('datagen pickup delay recipe does not use conventional slime ball tag')
components = (root / 'core/ModDataComponents.java').read_text()
if 'SYNC_TUNING' not in components or 'ExtraCodecs.NON_NEGATIVE_INT' not in components:
    errors.append('SYNC_TUNING does not use non-negative integer codec')

if errors:
    print('review static regressions: FAIL')
    for error in errors:
        print('- ' + error)
    sys.exit(1)
print('review static regressions: PASS')
