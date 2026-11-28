package io.github.langqi99.aenx_mekanical_create.client.ponder;

import com.simibubi.create.foundation.ponder.CreateSceneBuilder;
import io.github.langqi99.aenx_mekanical_create.content.BlockMekanicalFactoryPort;
import io.github.langqi99.aenx_mekanical_create.content.MekanicalFactoryPortMode;
import io.github.langqi99.aenx_mekanical_create.registry.ModBlocks;
import java.util.List;
import mekanism.common.block.basic.BlockStructuralGlass;
import mekanism.common.block.prefab.BlockBasicMultiblock;
import mekanism.common.block.prefab.BlockTile;
import mekanism.common.registries.MekanismBlocks;
import net.createmod.ponder.api.PonderPalette;
import net.createmod.ponder.api.scene.SceneBuilder;
import net.createmod.ponder.api.scene.SceneBuildingUtil;
import net.createmod.ponder.api.scene.Selection;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.phys.Vec3;

public final class MekanicalFactoryPonderScene {
   private static final int SHELL_MIN = 2;
   private static final int SHELL_MAX = 6;
   private static final int SHELL_BOTTOM = 1;
   private static final int SHELL_TOP = 5;
   private static final int FRONT_Z = 2;
   private static final BlockPos CONTROLLER = new BlockPos(4, 4, 2);
   private static final BlockPos INPUT_PORT = new BlockPos(3, 3, 2);
   private static final BlockPos CATALYST_PORT = new BlockPos(4, 3, 2);
   private static final BlockPos OUTPUT_PORT = new BlockPos(5, 3, 2);
   private static final BlockPos ENERGY_PORT = new BlockPos(4, 2, 2);
   private static final List<BlockPos> SPEED_CORES = List.of(new BlockPos(3, 2, 3), new BlockPos(3, 3, 3), new BlockPos(3, 4, 3), new BlockPos(3, 2, 4));
   private static final List<BlockPos> ENERGY_CORES = List.of(new BlockPos(4, 2, 3), new BlockPos(4, 3, 3), new BlockPos(4, 4, 3), new BlockPos(4, 3, 4));
   private static final List<BlockPos> FLUID_CORES = List.of(new BlockPos(5, 2, 3), new BlockPos(5, 3, 3));
   private static final List<BlockPos> CATALYST_CORES = List.of(new BlockPos(5, 4, 3), new BlockPos(5, 2, 4), new BlockPos(5, 3, 4));

   private MekanicalFactoryPonderScene() {
   }

   public static void build(SceneBuilder var0, SceneBuildingUtil var1) {
      CreateSceneBuilder var2 = new CreateSceneBuilder(var0);
      var2.title("mekanical_factory_structure", "Mekanical Factory Structure");
      var2.configureBasePlate(0, 0, 9);
      var2.scaleSceneView(0.58F);
      resetTemplate(var2, var1);
      showSupportedSizes(var2, var1);
      showShellAndExternalComponents(var2, var1);
      showInternalUpgrades(var2, var1);
   }

   private static void resetTemplate(CreateSceneBuilder var0, SceneBuildingUtil var1) {
      var0.world().setBlocks(var1.select().fromTo(0, 0, 0, 8, 0, 8), Blocks.SMOOTH_STONE.defaultBlockState(), false);
      var0.world().setBlocks(var1.select().layersFrom(1), Blocks.AIR.defaultBlockState(), false);
      var0.showBasePlate();
      var0.idle(12);
   }

   private static void showSupportedSizes(CreateSceneBuilder var0, SceneBuildingUtil var1) {
      showSizeWireframe(var0, 3, PonderPalette.GREEN, 52);
      var0.overlay()
         .showText(52)
         .attachKeyFrame()
         .colored(PonderPalette.GREEN)
         .text("The smallest valid factory is 3x3x3")
         .placeNearTarget()
         .pointAt(var1.vector().of(4.5, 4.0, 4.5));
      var0.idle(58);

      for (int var2 = 4; var2 <= 6; var2++) {
         showSizeWireframe(var0, var2, PonderPalette.WHITE, 16);
         var0.idle(16);
      }

      showSizeWireframe(var0, 7, PonderPalette.BLUE, 64);
      var0.overlay()
         .showText(64)
         .attachKeyFrame()
         .colored(PonderPalette.BLUE)
         .text("Every whole size through 7x7x7 is supported")
         .placeNearTarget()
         .pointAt(var1.vector().of(4.5, 8.0, 4.5));
      var0.idle(72);
   }

   private static void showSizeWireframe(CreateSceneBuilder var0, int var1, PonderPalette var2, int var3) {
      double var4 = 4.5 - (double)var1 / 2.0;
      double var6 = 4.5 + (double)var1 / 2.0;
      double var8 = 1.0;
      double var10 = (double)(1 + var1);
      Vec3 var12 = new Vec3(var4, var8, var4);
      Vec3 var13 = new Vec3(var6, var8, var4);
      Vec3 var14 = new Vec3(var4, var8, var6);
      Vec3 var15 = new Vec3(var6, var8, var6);
      Vec3 var16 = new Vec3(var4, var10, var4);
      Vec3 var17 = new Vec3(var6, var10, var4);
      Vec3 var18 = new Vec3(var4, var10, var6);
      Vec3 var19 = new Vec3(var6, var10, var6);
      var0.overlay().showBigLine(var2, var12, var13, var3);
      var0.overlay().showBigLine(var2, var13, var15, var3);
      var0.overlay().showBigLine(var2, var15, var14, var3);
      var0.overlay().showBigLine(var2, var14, var12, var3);
      var0.overlay().showBigLine(var2, var16, var17, var3);
      var0.overlay().showBigLine(var2, var17, var19, var3);
      var0.overlay().showBigLine(var2, var19, var18, var3);
      var0.overlay().showBigLine(var2, var18, var16, var3);
      var0.overlay().showBigLine(var2, var12, var16, var3);
      var0.overlay().showBigLine(var2, var13, var17, var3);
      var0.overlay().showBigLine(var2, var14, var18, var3);
      var0.overlay().showBigLine(var2, var15, var19, var3);
   }

   private static void showShellAndExternalComponents(CreateSceneBuilder var0, SceneBuildingUtil var1) {
      placeFiveByFiveShell(var0, var1);
      Selection var2 = shellSelection(var1);
      var0.world().showSection(var2, Direction.DOWN);
      var0.overlay()
         .showText(50)
         .attachKeyFrame()
         .text("This 5x5x5 shell is a clear mid-sized example")
         .placeNearTarget()
         .pointAt(var1.vector().blockSurface(new BlockPos(4, 5, 4), Direction.UP));
      var0.idle(58);
      var0.world().setBlock(CONTROLLER, controllerState(), false);
      var0.overlay().showOutline(PonderPalette.WHITE, "factory_controller", var1.select().position(CONTROLLER), 54);
      var0.overlay()
         .showText(54)
         .attachKeyFrame()
         .text("Place exactly one Controller and at least one Port on a flat face")
         .placeNearTarget()
         .pointAt(var1.vector().blockSurface(CONTROLLER, Direction.NORTH));
      var0.idle(62);
      var0.world().setBlock(INPUT_PORT, portState(MekanicalFactoryPortMode.INPUT), false);
      var0.idle(5);
      var0.world().setBlock(CATALYST_PORT, portState(MekanicalFactoryPortMode.CATALYST), false);
      var0.idle(5);
      var0.world().setBlock(OUTPUT_PORT, portState(MekanicalFactoryPortMode.OUTPUT), false);
      var0.idle(5);
      var0.world().setBlock(ENERGY_PORT, portState(MekanicalFactoryPortMode.ENERGY), false);
      var0.overlay().showOutline(PonderPalette.RED, "input_port", var1.select().position(INPUT_PORT), 66);
      var0.overlay().showOutline(PonderPalette.INPUT, "catalyst_port", var1.select().position(CATALYST_PORT), 66);
      var0.overlay().showOutline(PonderPalette.BLUE, "output_port", var1.select().position(OUTPUT_PORT), 66);
      var0.overlay().showOutline(PonderPalette.GREEN, "energy_port", var1.select().position(ENERGY_PORT), 66);
      var0.overlay()
         .showText(66)
         .attachKeyFrame()
         .text("Ports switch between red input, yellow catalyst, blue output, and green energy")
         .placeNearTarget()
         .pointAt(var1.vector().blockSurface(CATALYST_PORT, Direction.NORTH));
      var0.idle(74);
   }

   private static void showInternalUpgrades(CreateSceneBuilder var0, SceneBuildingUtil var1) {
      Selection var2 = var1.select().fromTo(2, 1, 2, 6, 5, 2);
      var0.world().hideSection(var2, Direction.NORTH);
      var0.rotateCameraY(18.0F);
      var0.idle(28);
      Selection var3 = positions(var1, SPEED_CORES);
      placeBlocks(var0, SPEED_CORES, ((BlockTile)ModBlocks.MEKANICAL_FACTORY_SPEED_CORE.get()).defaultBlockState());
      var0.world().showSection(var3, Direction.DOWN);
      var0.overlay().showOutline(PonderPalette.FAST, "speed_cores", var3, 50);
      var0.overlay()
         .showText(50)
         .attachKeyFrame()
         .colored(PonderPalette.FAST)
         .text("Every Speed Core increases processing speed; excess speed becomes parallel operations")
         .placeNearTarget()
         .pointAt(var1.vector().centerOf(3, 3, 3));
      var0.idle(58);
      Selection var4 = positions(var1, ENERGY_CORES);
      placeBlocks(var0, ENERGY_CORES, ((BlockTile)ModBlocks.MEKANICAL_FACTORY_ENERGY_CORE.get()).defaultBlockState());
      var0.world().showSection(var4, Direction.DOWN);
      var0.overlay().showOutline(PonderPalette.BLUE, "energy_cores", var4, 50);
      var0.overlay()
         .showText(50)
         .attachKeyFrame()
         .colored(PonderPalette.BLUE)
         .text("Every Energy Core adds 100 kFE of storage")
         .placeNearTarget()
         .pointAt(var1.vector().centerOf(4, 3, 3));
      var0.idle(58);
      Selection var5 = positions(var1, FLUID_CORES);
      placeBlocks(var0, FLUID_CORES, ((BlockTile)ModBlocks.MEKANICAL_FACTORY_FLUID_CORE.get()).defaultBlockState());
      var0.world().showSection(var5, Direction.DOWN);
      var0.overlay().showOutline(PonderPalette.GREEN, "fluid_cores", var5, 50);
      var0.overlay()
         .showText(50)
         .attachKeyFrame()
         .colored(PonderPalette.GREEN)
         .text("Only the first 2 Fluid Cores take effect")
         .placeNearTarget()
         .pointAt(var1.vector().centerOf(5, 3, 3));
      var0.idle(62);
      Selection var6 = positions(var1, CATALYST_CORES);
      placeBlocks(var0, CATALYST_CORES, ((BlockTile)ModBlocks.MEKANICAL_FACTORY_CATALYST_CORE.get()).defaultBlockState());
      var0.world().showSection(var6, Direction.DOWN);
      var0.overlay().showOutline(PonderPalette.INPUT, "catalyst_cores", var6, 50);
      var0.overlay()
         .showText(50)
         .attachKeyFrame()
         .colored(PonderPalette.INPUT)
         .text("Each of the first 3 Catalyst Cores unlocks 2 more slots")
         .placeNearTarget()
         .pointAt(var1.vector().centerOf(5, 3, 4));
      var0.idle(58);
      var0.rotateCameraY(-18.0F);
      var0.world().showSection(var2, Direction.SOUTH);
      var0.idle(36);
   }

   private static void placeFiveByFiveShell(CreateSceneBuilder var0, SceneBuildingUtil var1) {
      for (int var2 = 2; var2 <= 6; var2++) {
         for (int var3 = 1; var3 <= 5; var3++) {
            for (int var4 = 2; var4 <= 6; var4++) {
               int var5 = (var2 != 2 && var2 != 6 ? 0 : 1) + (var3 != 1 && var3 != 5 ? 0 : 1) + (var4 != 2 && var4 != 6 ? 0 : 1);
               if (var5 != 0) {
                  BlockState var6 = var5 >= 2
                     ? ((BlockBasicMultiblock)ModBlocks.MEKANICAL_FACTORY_CASING.get()).defaultBlockState()
                     : ((BlockStructuralGlass)MekanismBlocks.STRUCTURAL_GLASS.get()).defaultBlockState();
                  var0.world().setBlock(var1.grid().at(var2, var3, var4), var6, false);
               }
            }
         }
      }
   }

   private static Selection shellSelection(SceneBuildingUtil var0) {
      return var0.select()
         .fromTo(2, 1, 2, 6, 1, 6)
         .add(var0.select().fromTo(2, 5, 2, 6, 5, 6))
         .add(var0.select().fromTo(2, 2, 2, 2, 4, 6))
         .add(var0.select().fromTo(6, 2, 2, 6, 4, 6))
         .add(var0.select().fromTo(3, 2, 2, 5, 4, 2))
         .add(var0.select().fromTo(3, 2, 6, 5, 4, 6));
   }

   private static BlockState controllerState() {
      return (BlockState)((BlockBasicMultiblock)ModBlocks.FLUID_MEKANICAL_FACTORY.get())
         .defaultBlockState()
         .setValue(BlockStateProperties.HORIZONTAL_FACING, Direction.NORTH);
   }

   private static BlockState portState(MekanicalFactoryPortMode var0) {
      return (BlockState)((BlockMekanicalFactoryPort)ModBlocks.MEKANICAL_FACTORY_PORT.get()).defaultBlockState().setValue(BlockMekanicalFactoryPort.MODE, var0);
   }

   private static Selection positions(SceneBuildingUtil var0, List<BlockPos> var1) {
      Selection var2 = var0.select().position((BlockPos)var1.getFirst());

      for (int var3 = 1; var3 < var1.size(); var3++) {
         var2 = var2.add(var0.select().position((BlockPos)var1.get(var3)));
      }

      return var2;
   }

   private static void placeBlocks(CreateSceneBuilder var0, List<BlockPos> var1, BlockState var2) {
      for (BlockPos var4 : var1) {
         var0.world().setBlock(var4, var2, false);
      }
   }
}
