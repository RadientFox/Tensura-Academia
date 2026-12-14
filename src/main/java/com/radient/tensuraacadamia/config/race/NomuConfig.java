package com.radient.tensuraacadamia.config.race;

import io.github.manasmods.manascore.config.api.Comment;
import io.github.manasmods.manascore.config.api.ManasConfig;
import io.github.manasmods.tensura.config.race.RaceConfig;

// Same layout as Tensura's own race configs (tensura/race/human_config.toml)
public class NomuConfig extends ManasConfig {

    public Nomu Nomu = new Nomu();

    public static class Nomu extends RaceConfig.Default {
        @Comment("Minimal aura.")
        public double minAura = 1140.0;
        @Comment("Maximum aura.")
        public double maxAura = 1710.0;
        @Comment("Minimal magicule.")
        public double minMagicule = 50.0;
        @Comment("Maximum magicule.")
        public double maxMagicule = 70.0;
        @Comment("Bonus Size.")
        public double size = 0.1;
        @Comment("Bonus Max Health.")
        public double maxHealth = 20.0;
        @Comment("Bonus Max Spiritual Health.")
        public double maxSpiritualHealth = 0.0;
        @Comment("Bonus Attack Damage.")
        public double attack = 2.0;
        @Comment("Bonus Attack Speed.")
        public double attackSpeed = 0.0;
        @Comment("Bonus Knockback Resistance.")
        public double knockbackResistance = 0.2;
        @Comment("Bonus Movement Speed.")
        public double movementSpeed = 0.0;
        @Comment("Bonus Swimming Speed Multiplier.")
        public double swimSpeed = 0.0;

        public Nomu() {
        }

        @Override
        public double getMinAura() {
            return this.minAura;
        }

        @Override
        public double getMaxAura() {
            return this.maxAura;
        }

        @Override
        public double getMinMagicule() {
            return this.minMagicule;
        }

        @Override
        public double getMaxMagicule() {
            return this.maxMagicule;
        }

        @Override
        public double getSize() {
            return this.size;
        }

        @Override
        public double getMaxHealth() {
            return this.maxHealth;
        }

        @Override
        public double getMaxSpiritualHealth() {
            return this.maxSpiritualHealth;
        }

        @Override
        public double getAttack() {
            return this.attack;
        }

        @Override
        public double getAttackSpeed() {
            return this.attackSpeed;
        }

        @Override
        public double getKnockbackResistance() {
            return this.knockbackResistance;
        }

        @Override
        public double getMovementSpeed() {
            return this.movementSpeed;
        }

        @Override
        public double getSwimSpeed() {
            return this.swimSpeed;
        }
    }

    @Override
    public String getFileName() {
        return "tracadamia/race/nomu_config";
    }
}
