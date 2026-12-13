package com.breakinblocks.mienergytiers.config;

import com.breakinblocks.mienergytiers.power.UnderpowerPolicy;
import net.neoforged.neoforge.common.ModConfigSpec;

public final class HardEnergyConfig {
    public enum OverloadPolicy {
        REJECT,
        DESTRUCTIVE
    }

    public enum OverloadTarget {
        CABLE,
        MACHINE,
        CABLE_AND_MACHINE
    }

    public enum OverloadEffect {
        BREAK,
        BURN,
        EXPLODE
    }

    public enum DiagnosticLevel {
        OFF,
        DEBUG,
        INFO,
        WARN
    }

    public static final ModConfigSpec SPEC;
    public static final ModConfigSpec.EnumValue<OverloadPolicy> OVERLOAD_POLICY;
    public static final ModConfigSpec.EnumValue<OverloadTarget> OVERLOAD_TARGET;
    public static final ModConfigSpec.EnumValue<OverloadEffect> OVERLOAD_EFFECT;
    public static final ModConfigSpec.BooleanValue OVERLOAD_EXPLOSION_DAMAGES_TERRAIN;
    public static final ModConfigSpec.EnumValue<UnderpowerPolicy> UNDERPOWER_POLICY;
    public static final ModConfigSpec.EnumValue<DiagnosticLevel> DIAGNOSTIC_LEVEL;
    public static final ModConfigSpec.BooleanValue REJECT_UNTYPED_EXTERNAL_INPUT;

    static {
        ModConfigSpec.Builder builder = new ModConfigSpec.Builder();
        builder.push("strictEnergy");
        UNDERPOWER_POLICY = builder.comment(
                        "Behavior when an active electric recipe cannot draw its complete instantaneous EU/t.",
                        "PRESERVE_PROGRESS: pause without changing progress or inputs.",
                        "DECAY_ONLY: reverse by one processing tick per underpowered tick, stopping at zero without canceling the craft.",
                        "DECAY_AND_WASTE_INPUTS: reverse by one processing tick per underpowered tick; at zero, cancel without refunding inputs.")
                .defineEnum("underpowerPolicy", UnderpowerPolicy.PRESERVE_PROGRESS);
        OVERLOAD_POLICY = builder.comment(
                        "Behavior when a typed source exceeds the receiver voltage.",
                        "REJECT: cancel the transfer without changing blocks.",
                        "DESTRUCTIVE: permit the mismatched physical connection, cancel EU transfer, then emit smoke/sound and damage the energized overloaded cable or endpoint after network iteration.")
                .defineEnum("overloadPolicy", OverloadPolicy.REJECT);
        OVERLOAD_TARGET = builder.comment(
                        "What DESTRUCTIVE overload destroys.",
                        "CABLE: the cable connected to the lower-voltage machine. A machine fed straight from a generator or transformer, with no cable between them, is destroyed instead.",
                        "MACHINE: the machine or hatch that received the higher voltage, as in GregTech and IC2.",
                        "CABLE_AND_MACHINE: both.")
                .defineEnum("overloadTarget", OverloadTarget.CABLE);
        OVERLOAD_EFFECT = builder.comment(
                        "How DESTRUCTIVE overload destroys its target.",
                        "BREAK: smoke and a pop, and the block drops as an item.",
                        "BURN: the block burns away without dropping and leaves fire where fire can stand.",
                        "EXPLODE: the block is removed without dropping and explodes, stronger for higher offered voltage (LV 2, MV 3, HV 4, EV 5, Superconductor 6).")
                .defineEnum("overloadEffect", OverloadEffect.BREAK);
        OVERLOAD_EXPLOSION_DAMAGES_TERRAIN = builder.comment(
                        "Whether EXPLODE overload breaks surrounding blocks. When false the explosion still hurts entities.")
                .define("overloadExplosionDamagesTerrain", true);
        DIAGNOSTIC_LEVEL = builder.comment("Logging level for rejected overvoltage transfers.")
                .defineEnum("diagnosticLevel", DiagnosticLevel.DEBUG);
        REJECT_UNTYPED_EXTERNAL_INPUT = builder.comment(
                        "Reject FE/GrandPower input without an explicit voltage adapter.")
                .define("rejectUntypedExternalInput", true);
        builder.pop();
        SPEC = builder.build();
    }

    private HardEnergyConfig() {}
}
