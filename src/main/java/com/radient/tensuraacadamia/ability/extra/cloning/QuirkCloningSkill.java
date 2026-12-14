package com.radient.tensuraacadamia.ability.extra.cloning;

import com.mojang.logging.LogUtils;
import com.radient.tensuraacadamia.TensuraAcadamia;
import com.radient.tensuraacadamia.ability.ultimate.afo.AllForOneStock;
import com.radient.tensuraacadamia.ability.unique.quirks.CopyQuirk;
import com.radient.tensuraacadamia.config.skills.QuirkCloningConfig;
import com.radient.tensuraacadamia.config.skills.QuirkSkillsConfig;
import com.radient.tensuraacadamia.race.NomuRace;
import com.radient.tensuraacadamia.regestry.skills.QuirkSkills;
import io.github.manasmods.manascore.config.ConfigRegistry;
import io.github.manasmods.manascore.skill.api.ManasSkill;
import io.github.manasmods.manascore.skill.api.ManasSkillInstance;
import io.github.manasmods.manascore.skill.api.SkillAPI;
import io.github.manasmods.manascore.skill.impl.SkillStorage;
import io.github.manasmods.tensura.ability.SkillHelper;
import io.github.manasmods.tensura.ability.TensuraSkillInstance;
import io.github.manasmods.tensura.ability.skill.Skill;
import io.github.manasmods.tensura.damage.TensuraDamageSource;
import io.github.manasmods.tensura.util.EnergyHelper;
import net.minecraft.ChatFormatting;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.ItemTags;
import net.minecraft.tags.TagKey;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.SwordItem;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.living.LivingDamageEvent;
import net.neoforged.neoforge.event.entity.living.LivingIncomingDamageEvent;
import net.neoforged.neoforge.network.PacketDistributor;
import org.jetbrains.annotations.Nullable;
import org.slf4j.Logger;

import java.lang.reflect.Method;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import java.util.Set;


@EventBusSubscriber(modid = TensuraAcadamia.MODID)
public class QuirkCloningSkill extends Skill {

    private static final Logger LOGGER = LogUtils.getLogger();
    private static final QuirkSkillsConfig.QuirkCloning CONFIG = ConfigRegistry.getConfig(QuirkSkillsConfig.class).QuirkCloning;

    // QuirkCloningSkill.isCloned(SkillAPI.getSkillsFrom(player).getSkill(QuirkSkills.WARPING.get()).get())
    public static final String CLONED_TAG = "tracadamia_cloned";
    private static final String DNA_TAG = "Dna";
    private static final TagKey<Item> BLADES = TagKey.create(Registries.ITEM, ResourceLocation.fromNamespaceAndPath(TensuraAcadamia.MODID, "blades"));

    public QuirkCloningSkill() {
        super(SkillType.EXTRA);
    }

    public @Nullable ResourceLocation getSkillIcon() {
        return ResourceLocation.fromNamespaceAndPath("tracadamia", "textures/skill/extra/quirk_cloning.png");
    }

    @Override
    public int getMaxMastery() {
        return (int) CONFIG.masteryPoints;
    }

    @Override
    public int getModes(ManasSkillInstance instance) {
        return 1;
    }

    @Override
    public String getModeId(ManasSkillInstance instance, int mode) {
        return "quirk_cloning.clones";
    }

    @Override
    public double getDefaultAcquiringMagiculeCost() {
        return 0.0D;
    }

    @Override
    public int getAcquirementMastery(LivingEntity entity) {
        return 0;
    }

    @Override
    public boolean checkAcquiringRequirement(Player player, double newEP) {
        return owns(player, QuirkSkills.ALL_FOR_ONE.get()) || owns(player, QuirkSkills.LifeForce.get());
    }

    private static boolean owns(LivingEntity entity, ManasSkill skill) {
        return SkillAPI.getSkillsFrom(entity).getSkill(skill).filter(instance -> !instance.isTemporarySkill() && instance.getMastery() >= 0.0D).isPresent();
    }

    public static Optional<ManasSkillInstance> getCloning(LivingEntity entity) {
        return SkillAPI.getSkillsFrom(entity).getSkill(QuirkSkills.QUIRK_CLONING.get()).filter(instance -> instance.getMastery() >= 0.0D);
    }

    private static QuirkCloningConfig.Clones clones() {
        return ConfigRegistry.getConfig(QuirkCloningConfig.class).Clones;
    }

    public static boolean isQuirk(@Nullable ManasSkill skill) {
        return skill instanceof Skill typed && typed.getType() == SkillType.UNIQUE && TensuraAcadamia.MODID.equals(skill.getRegistryName().getNamespace());
    }

    public static List<ManasSkillInstance> quirksOf(LivingEntity entity) {
        List<ManasSkillInstance> quirks = new ArrayList<>();
        for (ManasSkillInstance instance : SkillAPI.getSkillsFrom(entity).getLearnedSkills()) {
            if (isQuirk(instance.getSkill()) && instance.getMastery() >= 0.0D && !instance.isTemporarySkill() && !CopyQuirk.isCopiedSkill(instance)) {
                quirks.add(instance);
            }
        }
        return quirks;
    }

    public static boolean isCloned(@Nullable ManasSkillInstance instance) {
        CompoundTag tag = instance == null ? null : instance.getTag();
        return tag != null && tag.getBoolean(CLONED_TAG);
    }

    public static double getCostMultiplier(@Nullable ManasSkillInstance instance) {
        return isCloned(instance) ? Math.max(0.0D, CONFIG.clonedCostMultiplier) : 1.0D;
    }

    private static boolean cloneable(@Nullable ResourceLocation quirk) {
        return quirk != null && isQuirk(SkillAPI.getSkillRegistry().get(quirk)) && !clones().blacklist.contains(quirk.toString());
    }

   // blade check
    private static boolean isBlade(ItemStack stack) {
        if (stack.isEmpty()) {
            return false;
        }
        if (stack.is(ItemTags.SWORDS) || stack.is(BLADES) || stack.getItem() instanceof SwordItem) {
            return true;
        }
        return BuiltInRegistries.ITEM.getKey(stack.getItem()).getPath().contains("knife") || stack.getHoverName().getString().toLowerCase(Locale.ROOT).contains("knife");
    }

    @SubscribeEvent
    public static void onSampleHit(LivingDamageEvent.Post event) {
        LivingEntity target = event.getEntity();
        DamageSource source = event.getSource();
        if (target.level().isClientSide || event.getNewDamage() <= 0.0F || !(source.getEntity() instanceof LivingEntity attacker)
                || source.getDirectEntity() != attacker || attacker == target || !isBlade(attacker.getMainHandItem())) {
            return;
        }
        ManasSkillInstance instance = getCloning(attacker).orElse(null);
        if (instance == null) {
            return;
        }
        List<ManasSkillInstance> quirks = quirksOf(target);
        if (quirks.isEmpty() || attacker.getRandom().nextDouble() >= CONFIG.sampleChance) {
            return;
        }

        ResourceLocation quirk = quirks.get(attacker.getRandom().nextInt(quirks.size())).getSkillId();
        if (attacker instanceof Player player) {
            ItemStack dna = QuirkDnaItem.of(quirk);
            if (!player.getInventory().add(dna)) {
                player.drop(dna, false);
            }
            player.displayClientMessage(Component.translatable("tracadamia.skill.quirk_cloning.dna_collected", QuirkDnaItem.quirkName(quirk)).withStyle(ChatFormatting.GREEN), true);
        } else {
            Map<ResourceLocation, Integer> bank = bank(instance);
            bank.merge(quirk, 1, Integer::sum);
            setBank(instance, attacker, bank);
        }
        attacker.level().playSound(null, attacker.getX(), attacker.getY(), attacker.getZ(), SoundEvents.BOTTLE_FILL, SoundSource.PLAYERS, 0.8F, 1.4F);
        instance.addMasteryPoint(attacker);
    }


    @Override
    public void onPressed(ManasSkillInstance instance, LivingEntity entity, int keyNumber, int mode) {
        if (!(entity instanceof ServerPlayer player)) {
            return;
        }
        if (player.isShiftKeyDown()) {
            deposit(instance, player);
        }
        sendEntries(player, instance);
    }

    private static void deposit(ManasSkillInstance instance, ServerPlayer player) {
        for (InteractionHand hand : InteractionHand.values()) {
            ItemStack held = player.getItemInHand(hand);
            ResourceLocation quirk = QuirkDnaItem.getQuirk(held);
            if (quirk == null) {
                continue;
            }
            int amount = held.getCount();
            Map<ResourceLocation, Integer> bank = bank(instance);
            int stored = bank.merge(quirk, amount, Integer::sum);
            setBank(instance, player, bank);
            held.shrink(amount);
            player.displayClientMessage(Component.translatable("tracadamia.skill.quirk_cloning.dna_added", amount, QuirkDnaItem.quirkName(quirk), stored).withStyle(ChatFormatting.GREEN), true);
            player.level().playSound(null, player.getX(), player.getY(), player.getZ(), SoundEvents.BREWING_STAND_BREW, SoundSource.PLAYERS, 0.8F, 1.3F);
            return;
        }
    }

    private static Map<ResourceLocation, Integer> bank(ManasSkillInstance instance) {
        Map<ResourceLocation, Integer> bank = new LinkedHashMap<>();
        CompoundTag tag = instance.getTag();
        if (tag == null) {
            return bank;
        }
        CompoundTag stored = tag.getCompound(DNA_TAG);
        for (String key : stored.getAllKeys()) {
            ResourceLocation id = ResourceLocation.tryParse(key);
            if (id != null && stored.getInt(key) > 0) {
                bank.put(id, stored.getInt(key));
            }
        }
        return bank;
    }

    private static void setBank(ManasSkillInstance instance, LivingEntity entity, Map<ResourceLocation, Integer> bank) {
        CompoundTag stored = new CompoundTag();
        bank.forEach((id, amount) -> {
            if (amount > 0) {
                stored.putInt(id.toString(), amount);
            }
        });
        instance.getOrCreateTag().put(DNA_TAG, stored);
        instance.markDirty();
        SkillAPI.getSkillsFrom(entity).markDirty();
    }

    private record Recipe(ResourceLocation result, int index, Map<ResourceLocation, Integer> dna) {
    }

    // How much dna a quirk needs
    private static int samplesNeeded(ResourceLocation quirk) {
        for (String line : clones().samplesOverrides) {
            String[] sides = line.split("=", 2);
            if (sides.length == 2 && quirk.equals(ResourceLocation.tryParse(sides[0].trim()))) {
                return Math.max(1, parse(sides[1], clones().samplesNeeded));
            }
        }
        return Math.max(1, clones().samplesNeeded);
    }

    private static Recipe ownRecipe(ResourceLocation quirk) {
        return new Recipe(quirk, -1, Map.of(quirk, samplesNeeded(quirk)));
    }

    // "tracadamia:warp_gate = tracadamia:cloud * 1, tracadamia:warping * 1" -> Warp Gate needs 1 Cloud DNA and 1 Warping DNA
    private static List<Recipe> mixedRecipes() {
        List<Recipe> recipes = new ArrayList<>();
        List<String> lines = clones().mixedClones;
        for (int index = 0; index < lines.size(); index++) {
            String[] sides = lines.get(index).split("=", 2);
            ResourceLocation result = sides.length == 2 ? ResourceLocation.tryParse(sides[0].trim()) : null;
            if (!cloneable(result)) {
                continue;
            }
            Map<ResourceLocation, Integer> dna = new LinkedHashMap<>();
            for (String part : sides[1].split(",")) {
                String[] amount = part.split("\\*", 2);
                ResourceLocation id = ResourceLocation.tryParse(amount[0].trim());
                int count = amount.length == 2 ? parse(amount[1], 1) : 1;
                if (id != null && count > 0) {
                    dna.merge(id, count, Integer::sum);
                }
            }
            if (!dna.isEmpty()) {
                recipes.add(new Recipe(result, index, dna));
            }
        }
        return recipes;
    }

    private static int parse(String text, int fallback) {
        try {
            return Integer.parseInt(text.trim());
        } catch (NumberFormatException exception) {
            return fallback;
        }
    }

    private static @Nullable Recipe findRecipe(ResourceLocation quirk, int index) {
        if (index < 0) {
            return cloneable(quirk) ? ownRecipe(quirk) : null;
        }
        return mixedRecipes().stream().filter(recipe -> recipe.index() == index && recipe.result().equals(quirk)).findFirst().orElse(null);
    }

    private static Set<ResourceLocation> owned(LivingEntity user) {
        Set<ResourceLocation> owned = new HashSet<>();
        for (ManasSkillInstance quirk : quirksOf(user)) {
            owned.add(quirk.getSkillId());
        }
        return owned;
    }

    private static CloningPayloads.Entry entry(Recipe recipe, Set<ResourceLocation> owned, Map<ResourceLocation, Integer> bank) {
        List<CloningPayloads.Need> needs = new ArrayList<>();
        recipe.dna().forEach((dna, amount) -> needs.add(new CloningPayloads.Need(dna, amount, owned.contains(dna) ? -1 : bank.getOrDefault(dna, 0))));
        return new CloningPayloads.Entry(recipe.result(), recipe.index(), needs);
    }

    public static List<CloningPayloads.Entry> entries(LivingEntity user, ManasSkillInstance instance) {
        Set<ResourceLocation> owned = owned(user);
        Map<ResourceLocation, Integer> bank = bank(instance);
        List<ResourceLocation> quirks = new ArrayList<>(owned);
        for (ResourceLocation dna : bank.keySet()) {
            if (!quirks.contains(dna)) {
                quirks.add(dna);
            }
        }
        quirks.sort(Comparator.comparing(id -> QuirkDnaItem.quirkName(id).getString()));

        List<CloningPayloads.Entry> entries = new ArrayList<>();
        for (ResourceLocation quirk : quirks) {
            if (cloneable(quirk)) {
                entries.add(entry(ownRecipe(quirk), owned, bank));
            }
        }
        for (Recipe recipe : mixedRecipes()) {
            if (recipe.dna().keySet().stream().anyMatch(dna -> owned.contains(dna) || bank.getOrDefault(dna, 0) > 0)) {
                entries.add(entry(recipe, owned, bank));
            }
        }
        return entries;
    }

    private static void sendEntries(ServerPlayer player, ManasSkillInstance instance) {
        PacketDistributor.sendToPlayer(player, new CloningPayloads.ClonesPayload(entries(player, instance)));
    }

    public static void makeClone(ServerPlayer player, ResourceLocation quirk, int index) {
        ManasSkillInstance instance = getCloning(player).orElse(null);
        Recipe recipe = findRecipe(quirk, index);
        if (instance == null || recipe == null) {
            return;
        }
        Set<ResourceLocation> owned = owned(player);
        Map<ResourceLocation, Integer> bank = bank(instance);
        if (!entry(recipe, owned, bank).ready()) {
            player.displayClientMessage(Component.translatable("tracadamia.skill.quirk_cloning.missing_dna").withStyle(ChatFormatting.RED), true);
            sendEntries(player, instance);
            return;
        }
        if (CONFIG.cloneMagiculeCost > 0.0D && EnergyHelper.isOutOfEnergy(player, 0.0D, CONFIG.cloneMagiculeCost)) {
            sendEntries(player, instance);
            return;
        }

        recipe.dna().forEach((dna, amount) -> {
            if (!owned.contains(dna)) {
                bank.merge(dna, -amount, Integer::sum);
            }
        });
        setBank(instance, player, bank);
        ItemStack clone = ClonedQuirkItem.of(quirk);
        if (!player.getInventory().add(clone)) {
            player.drop(clone, false);
        }
        player.displayClientMessage(Component.translatable("tracadamia.skill.quirk_cloning.cloned", QuirkDnaItem.quirkName(quirk)).withStyle(ChatFormatting.GREEN), true);
        player.level().playSound(null, player.getX(), player.getY(), player.getZ(), SoundEvents.BREWING_STAND_BREW, SoundSource.PLAYERS, 1.0F, 0.9F);
        instance.addMasteryPoint(player);
        sendEntries(player, instance);
    }


    // Implant(player, QuirkSkills.WARPING.get()) -> they learn Warping with CLONED_TAG on it
    public static ManasSkillInstance clone(ManasSkill skill) {
        TensuraSkillInstance instance = new TensuraSkillInstance(skill);
        instance.getOrCreateTag().putBoolean("NoMagiculeCost", true);
        instance.getOrCreateTag().putBoolean(CLONED_TAG, true);
        return instance;
    }

    public static boolean implant(LivingEntity target, ManasSkill skill) {
        if (SkillAPI.getSkillsFrom(target).getSkill(skill).isPresent()) {
            return false;
        }
        return SkillHelper.learnSkill(target, clone(skill));
    }

    public static double implantChance(LivingEntity subject) {
        if (NomuRace.isNomu(subject)) {
            return Mth.clamp(CONFIG.nomuImplantChance, 0.0D, 1.0D);
        }
        double chance = CONFIG.implantChance - quirksOf(subject).size() * CONFIG.implantChanceReduction;
        return Mth.clamp(chance, Mth.clamp(CONFIG.implantMinChance, 0.0D, 1.0D), 1.0D);
    }

    public static double nomuChance(LivingEntity subject) {
        return NomuRace.isNomu(subject) ? 0.0D : (1.0D - implantChance(subject)) * Mth.clamp(CONFIG.nomuChance, 0.0D, 1.0D);
    }

    // Cloned quirks deal 15% less damage
    @SubscribeEvent(priority = EventPriority.LOW)
    public static void onClonedHit(LivingIncomingDamageEvent event) {
        if (event.getEntity().level().isClientSide || !(event.getSource().getEntity() instanceof LivingEntity attacker)) {
            return;
        }
        ManasSkillInstance ability = ((TensuraDamageSource) event.getSource()).tensura$getAbilityInstance();
        if (ability == null) {
            return;
        }
        ManasSkillInstance owned = SkillAPI.getSkillsFrom(attacker).getSkill(ability.getSkill()).orElse(ability);
        if (isCloned(owned) || isCloned(ability)) {
            event.setAmount(event.getAmount() * (float) (1.0D - Mth.clamp(CONFIG.clonedDamageReduction, 0.0D, 1.0D)));
        }
    }


    public static boolean stockpile(ServerPlayer player, ResourceLocation quirk) {
        ManasSkill skill = SkillAPI.getSkillRegistry().get(quirk);
        SkillStorage storage = SkillAPI.getSkillsFrom(player);
        if (skill == null || storage.getSkill(QuirkSkills.ALL_FOR_ONE.get()).isEmpty()) {
            return false;
        }
        if (!AllForOneStock.canHandle(skill)) {
            player.displayClientMessage(Component.translatable("tracadamia.skill.quirk_cloning.cant_stockpile", skill.getName()).withStyle(ChatFormatting.RED), true);
            return false;
        }

        ManasSkillInstance clone = clone(skill);
        boolean added = storage.getSkill(skill).isPresent() ? addCopy(player, clone) : SkillHelper.learnSkill(player, clone);
        if (added) {
            player.displayClientMessage(Component.translatable("tracadamia.skill.quirk_cloning.stockpiled", skill.getName()).withStyle(ChatFormatting.DARK_PURPLE), true);
            player.level().playSound(null, player.getX(), player.getY(), player.getZ(), SoundEvents.SOUL_ESCAPE.value(), SoundSource.PLAYERS, 1.2F, 0.7F);
        }
        return added;
    }

    private static boolean addCopy(LivingEntity owner, ManasSkillInstance clone) {
        try {
            Method method = AllForOneStock.class.getDeclaredMethod("addCopy", LivingEntity.class, ManasSkillInstance.class);
            method.setAccessible(true);
            method.invoke(null, owner, clone);
            return true;
        } catch (ReflectiveOperationException | RuntimeException exception) {
            LOGGER.warn("Couldn't add a cloned quirk to All For One's stock", exception);
            return false;
        }
    }

}
