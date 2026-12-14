package com.radient.tensuraacadamia.config;

import com.radient.tensuraacadamia.config.skills.OFAConfig;
import com.radient.tensuraacadamia.config.skills.AFOConfig;
import com.radient.tensuraacadamia.config.skills.QuirkSkillsConfig;
import com.radient.tensuraacadamia.config.skills.QuirkCloningConfig;
import com.radient.tensuraacadamia.config.race.NomuConfig;
import io.github.manasmods.manascore.config.ConfigRegistry;

public class AcadamiaConfigs {
    public AcadamiaConfigs() {
    }

    public static void init() {

        ConfigRegistry.registerConfig(new QuirkSkillsConfig());
        ConfigRegistry.registerConfig(new OFAConfig());
        ConfigRegistry.registerConfig(new AFOConfig());
        ConfigRegistry.registerConfig(new QuirkCloningConfig());
        ConfigRegistry.registerConfig(new NomuConfig());
    }
}
