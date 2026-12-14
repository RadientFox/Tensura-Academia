package com.radient.tensuraacadamia.config.skills;

import io.github.manasmods.manascore.config.api.Comment;
import io.github.manasmods.manascore.config.api.ManasConfig;
import io.github.manasmods.manascore.config.api.ManasSubConfig;

import java.util.List;


public class QuirkCloningConfig extends ManasConfig {

    public Clones Clones = new Clones();

    public static class Clones extends ManasSubConfig {
        @Comment("Clones: DNA samples of a quirk needed to clone it")
        public int samplesNeeded = 3;
        @Comment("Clones: Quirks that need a different amount of their own DNA")
        public List<String> samplesOverrides = List.of("tracadamia:all_for_one = 5");
        @Comment("Clones: Quirks made by mixing DNA")
        public List<String> mixedClones = List.of("tracadamia:warp_gate = tracadamia:cloud * 1, tracadamia:warping * 1");
        @Comment("Clones: Quirks that can't be cloned")
        public List<String> blacklist = List.of();

        public Clones() {
        }
    }

    @Override
    public String getFileName() {
        return "tracadamia/ability/skill/quirk_cloning_config";
    }
}
