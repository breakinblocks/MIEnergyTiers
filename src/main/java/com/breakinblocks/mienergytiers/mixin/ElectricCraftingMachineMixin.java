package com.breakinblocks.mienergytiers.mixin;

import aztech.modern_industrialization.api.energy.CableTier;
import aztech.modern_industrialization.machines.blockentities.ElectricCraftingMachineBlockEntity;
import aztech.modern_industrialization.machines.components.CrafterComponent;
import aztech.modern_industrialization.machines.components.EnergyComponent;
import aztech.modern_industrialization.machines.components.UpgradeComponent;
import aztech.modern_industrialization.machines.guicomponents.EnergyBar;
import aztech.modern_industrialization.machines.recipe.MachineRecipe;
import aztech.modern_industrialization.util.Simulation;
import com.breakinblocks.mienergytiers.api.MIEnergyTiersApi;
import com.breakinblocks.mienergytiers.energy.AmperagePolicy;
import com.breakinblocks.mienergytiers.energy.TierUtil;
import com.breakinblocks.mienergytiers.gui.HardPowerGuiComponent;
import com.breakinblocks.mienergytiers.power.EnergyFreeRecipes;
import com.breakinblocks.mienergytiers.power.HardPowerError;
import com.breakinblocks.mienergytiers.power.HardPowerState;
import com.breakinblocks.mienergytiers.power.HardPowerStateHolder;
import com.breakinblocks.mienergytiers.power.InstantaneousPowerTracker;
import com.breakinblocks.mienergytiers.power.RecipeVoltagePolicy;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(ElectricCraftingMachineBlockEntity.class)
abstract class ElectricCraftingMachineMixin implements HardPowerStateHolder, RecipeVoltagePolicy {
    @Shadow
    @Final
    private EnergyComponent energy;

    @Shadow
    @Final
    private UpgradeComponent upgrades;

    @Shadow
    public abstract CableTier getCableTier();

    @Unique
    private final HardPowerState miEnergyTiers$powerState = new HardPowerState();

    @Override
    public HardPowerState miEnergyTiers$getHardPowerState() {
        return miEnergyTiers$powerState;
    }

    @Inject(method = "<init>", at = @At("TAIL"))
    private void miEnergyTiers$registerPowerGui(CallbackInfo ci) {
        ElectricCraftingMachineBlockEntity machine = (ElectricCraftingMachineBlockEntity) (Object) this;
        EnergyBar energyBar = machine.guiComponents.getNullable(EnergyBar.class);
        int renderX = energyBar == null ? 39 : energyBar.params.renderX();
        int renderY = energyBar == null ? 65 : energyBar.params.renderY();
        if (energyBar != null) machine.guiComponents.unregister(energyBar);
        ((MachineBlockEntityAccessor) this)
                .miEnergyTiers$registerGuiComponent(new HardPowerGuiComponent(
                        () -> miEnergyTiers$powerState,
                        machine.getCrafterComponent()::hasActiveRecipe,
                        () -> machine.getLevel() == null
                                ? 0
                                : InstantaneousPowerTracker.received(
                                        energy, machine.getLevel().getGameTime()),
                        () -> machine.getLevel() == null
                                ? 0
                                : InstantaneousPowerTracker.available(
                                        energy, machine.getLevel().getGameTime()),
                        () -> machine.getLevel() == null
                                ? null
                                : InstantaneousPowerTracker.inputTier(
                                        energy, machine.getLevel().getGameTime()),
                        renderX,
                        renderY,
                        false));
    }

    @Override
    public boolean miEnergyTiers$isVoltageAllowed(MachineRecipe recipe) {
        if (EnergyFreeRecipes.isFree(recipe)) {
            return true;
        }
        CableTier required = TierUtil.forEu(recipe.eu);
        CableTier installed = miEnergyTiers$tier();
        boolean allowed = installed.compareTo(required) >= 0;
        if (!allowed) {
            miEnergyTiers$powerState.update(recipe.eu, 0, required, installed, HardPowerError.WRONG_RECIPE_TIER);
        }
        return allowed;
    }

    @Override
    public boolean miEnergyTiers$hasStartPower(MachineRecipe recipe) {
        ElectricCraftingMachineBlockEntity machine = (ElectricCraftingMachineBlockEntity) (Object) this;
        if (EnergyFreeRecipes.isFree(recipe) || machine.getLevel() == null) return true;
        long fresh =
                InstantaneousPowerTracker.received(energy, machine.getLevel().getGameTime());
        if (fresh >= recipe.eu) return true;
        miEnergyTiers$powerState.update(
                recipe.eu,
                fresh,
                TierUtil.forEu(recipe.eu),
                miEnergyTiers$tier(),
                HardPowerError.INSUFFICIENT_INSTANTANEOUS_POWER);
        return false;
    }

    @Override
    public long miEnergyTiers$maxRecipeEu() {
        return AmperagePolicy.maxRecipeEu(miEnergyTiers$tier(), upgrades.getAddMaxEUPerTick());
    }

    @Inject(method = "getMaxRecipeEu", at = @At("HEAD"), cancellable = true)
    private void miEnergyTiers$applyVoltageCap(CallbackInfoReturnable<Long> cir) {
        cir.setReturnValue(miEnergyTiers$maxRecipeEu());
    }

    @Inject(method = "consumeEu", at = @At("HEAD"), cancellable = true)
    private void miEnergyTiers$atomicDraw(long requested, Simulation simulation, CallbackInfoReturnable<Long> cir) {
        CableTier installed = miEnergyTiers$tier();
        CableTier required = miEnergyTiers$recipeTier(requested);
        long gameTick =
                ((ElectricCraftingMachineBlockEntity) (Object) this).getLevel().getGameTime();
        CableTier inputTier = InstantaneousPowerTracker.inputTier(energy, gameTick);
        if (required.compareTo(installed) > 0) {
            if (simulation == Simulation.ACT) {
                miEnergyTiers$powerState.update(requested, 0, required, installed, HardPowerError.WRONG_RECIPE_TIER);
            }
            cir.setReturnValue(0L);
            return;
        }

        long draw = Math.min(requested, miEnergyTiers$maxRecipeEu());
        if (draw <= 0) {
            cir.setReturnValue(0L);
            return;
        }

        long available = Math.min(
                energy.consumeEu(draw, Simulation.SIMULATE), InstantaneousPowerTracker.available(energy, gameTick));
        long floor = miEnergyTiers$recipeFloor(draw);
        if (available < draw && available >= floor) {
            if (simulation == Simulation.ACT) {
                if (!InstantaneousPowerTracker.spend(energy, gameTick, available)) {
                    throw new IllegalStateException(
                            "Instantaneous MI power budget changed between simulation and commit");
                }
                if (energy.consumeEu(available, Simulation.ACT) != available) {
                    throw new IllegalStateException("MI energy storage changed between atomic simulation and commit");
                }
                miEnergyTiers$powerState.clear(draw, available, required, inputTier);
            }
            cir.setReturnValue(available);
            return;
        }
        if (available != draw) {
            if (simulation == Simulation.ACT) {
                miEnergyTiers$powerState.update(
                        draw, available, required, inputTier, HardPowerError.INSUFFICIENT_INSTANTANEOUS_POWER);
            }
            cir.setReturnValue(0L);
            return;
        }

        if (simulation == Simulation.ACT) {
            if (!InstantaneousPowerTracker.spend(energy, gameTick, draw)) {
                throw new IllegalStateException("Instantaneous MI power budget changed between simulation and commit");
            }
            long consumed = energy.consumeEu(draw, Simulation.ACT);
            if (consumed != draw) {
                throw new IllegalStateException("MI energy storage changed between atomic simulation and commit");
            }
            miEnergyTiers$powerState.clear(draw, draw, required, inputTier);
        }
        cir.setReturnValue(draw);
    }

    @Unique
    private CableTier miEnergyTiers$tier() {
        return MIEnergyTiersApi.effectiveTier((ElectricCraftingMachineBlockEntity) (Object) this, getCableTier());
    }

    @Unique
    private long miEnergyTiers$recipeFloor(long draw) {
        CrafterComponent crafter = ((ElectricCraftingMachineBlockEntity) (Object) this).getCrafterComponent();
        if (!crafter.hasActiveRecipe()) return draw;
        long base = crafter.getBaseRecipeEu();
        return base > 0 && base < draw ? base : draw;
    }

    @Unique
    private CableTier miEnergyTiers$recipeTier(long requested) {
        CrafterComponent crafter = ((ElectricCraftingMachineBlockEntity) (Object) this).getCrafterComponent();
        return TierUtil.forEu(crafter.hasActiveRecipe() ? crafter.getBaseRecipeEu() : requested);
    }
}
