package com.radient.tensuraacadamia.config.skills;

import io.github.manasmods.manascore.config.api.Comment;
import io.github.manasmods.manascore.config.api.ManasConfig;
import io.github.manasmods.manascore.config.api.ManasSubConfig;

import java.util.List;

public class QuirkSkillsConfig extends ManasConfig {

    public Power_Stock Power_Stock = new Power_Stock();
    public QuirkBestowal QuirkBestowal = new QuirkBestowal();
    public DangerSense DangerSense = new DangerSense();
    public MuscleAugmentation MuscleAugmentation = new MuscleAugmentation();
    public FatAbsorption FatAbsorption = new FatAbsorption();
    public QuadArms QuadArms = new QuadArms();
    public ImpactRecoil ImpactRecoil = new ImpactRecoil();
    public WeatherManipulation WeatherManipulation = new WeatherManipulation();
    public Strongarm Strongarm = new Strongarm();
    public KineticBooster KineticBooster = new KineticBooster();
    public SpringlikeLimbs SpringlikeLimbs = new SpringlikeLimbs();
    public AbsorbAndRelease AbsorbAndRelease = new AbsorbAndRelease();
    public Rupture Rupture = new Rupture();
    public Burst Burst = new Burst();
    public LifeForce LifeForce = new LifeForce();
    public Multiplier Multiplier = new Multiplier();
    public Mole Mole = new Mole();
    public ShockAbsorption ShockAbsorption = new ShockAbsorption();
    public Telekinesis Telekinesis = new Telekinesis();
    public Scanning Scanning = new Scanning();
    public Neutralization Neutralization = new Neutralization();
    public Infrared Infrared = new Infrared();
    public Attraction Attraction = new Attraction();
    public VibrationDetection VibrationDetection = new VibrationDetection();
    public Vibrate Vibrate = new Vibrate();
    public DupliArms DupliArms = new DupliArms();
    public BodyMorph BodyMorph = new BodyMorph();
    public ExtraArms ExtraArms = new ExtraArms();
    public Tail Tail = new Tail();
    public ZeroGravity ZeroGravity = new ZeroGravity();
    public BodyBulk BodyBulk = new BodyBulk();
    public Bruiser Bruiser = new Bruiser();
    public Endurance Endurance = new Endurance();
    public Jet Jet = new Jet();
    public Gigantification Gigantification = new Gigantification();
    public TransformingArms TransformingArms = new TransformingArms();
    public Landmine Landmine = new Landmine();
    public SlideAndGlide SlideAndGlide = new SlideAndGlide();
    public Rewind Rewind = new Rewind();
    public FierceWings FierceWings = new FierceWings();
    public Spider Spider = new Spider();
    public Grabbing Grabbing = new Grabbing();
    public Electrification Electrification = new Electrification();
    public Weld Weld = new Weld();
    public Whale Whale = new Whale();
    public WholeBodyLens WholeBodyLens = new WholeBodyLens();
    public Wing Wing = new Wing();
    public ZombieVirus ZombieVirus = new ZombieVirus();
    public WaterPump WaterPump = new WaterPump();
    public WaterGun WaterGun = new WaterGun();
    public WaterControl WaterControl = new WaterControl();
    public Voyance Voyance = new Voyance();
    public ViralCosmos ViralCosmos = new ViralCosmos();
    public ToolArms ToolArms = new ToolArms();
    public TongueTank TongueTank = new TongueTank();
    public PainBlocker PainBlocker = new PainBlocker();
    public FierceGains FierceGains = new FierceGains();
    public MuscleExpansion MuscleExpansion = new MuscleExpansion();
    public TwinImpact TwinImpact = new TwinImpact();
    public Traject Traject = new Traject();
    public TreeFrog TreeFrog = new TreeFrog();
    public Tripod Tripod = new Tripod();
    public Warping Warping = new Warping();
    public NewOrder NewOrder = new NewOrder();
    public Blueflame Blueflame = new Blueflame();
    public Hellflame Hellflame = new Hellflame();
    public Soul Soul = new Soul();
    public PlusUltra PlusUltra = new PlusUltra();
    public Frost Frost = new Frost();
    public IcePly IcePly = new IcePly();
    public FlySwatter FlySwatter = new FlySwatter();
    public HeavyPayload HeavyPayload = new HeavyPayload();
    public AirCannon AirCannon = new AirCannon();
    public AirWalk AirWalk = new AirWalk();
    public QuirkCloning QuirkCloning = new QuirkCloning();
    public Comic Comic = new Comic();
    public SprayBottle SprayBottle = new SprayBottle();
    public Luminescence Luminescence = new Luminescence();
    public Blast Blast = new Blast();
    public AssaultDust AssaultDust = new AssaultDust();

    public static class AssaultDust extends ManasSubConfig {
        public double dustblowerAura = 100;
        public int dustblowerCooldown = 3;
        public int dustySeconds = 30;
        public double dustblowerRange = 12;
        public double duststormAura = 2000;
        public int duststormCooldown = 20;
        public int duststormTravelSeconds = 5;
        public int duststormDebuffSeconds = 5;
        public double compressionAura = 10000;
        public int compressionCooldown = 60;
    }

    public static class Blast extends ManasSubConfig {
        @Comment("Maximum block hardness Big Ass Blast can destroy. Negative-hardness blocks are always protected.")
        public double maxBlockHardness = 3;
    }



    public QuirkSkillsConfig() {
    }

    public String getFileName() {
        return "tracadamia/ability/skill/quirk_config";
    }


    public static class Power_Stock extends ManasSubConfig {
        @Comment("Aura Acquirement Cost.")
        public double apAcquirement = 100_000.0;
        @Comment("Skill Mastery Points.")
        public double masteryPoints = 2_500.0;
        @Comment("Chance to activate Evolving Might")
        public double evolvingMight = 0.15;
        @Comment("Power percent used for Evolving Might")
        public double evolvingMightPower = 0.25;
        @Comment("Evolving Might Cooldown.")
        public double MightCooldown = 10.0;
        @Comment("Stockpile damage conversion.")
        public double stockpileConversion = 0.01;

        public Power_Stock() {
        }
    }

    public static class QuirkBestowal extends ManasSubConfig {
        @Comment("Magicule Acquirement Cost.")
        public double mpAcquirement = 100.0;
        @Comment("Skill Mastery Points.")
        public double masteryPoints = 2_500.0;
        @Comment("The chant speed multiplier when activated.")
        public double chantSpeed = 2.0;
        @Comment("The bonus movement speed when activated.")
        public double movementSpeed = 0.01;
        @Comment("The bonus movement speed when activated with mastery.")
        public double movementSpeedMastered = 0.02;
        @Comment("The bonus movement speed when activated.")
        public double attackSpeed = 0.2;
        @Comment("The bonus movement speed when activated with mastery.")
        public double attackSpeedMastered = 0.4;
        @Comment("Should Power Stock be obtainable naturally")
        public boolean powerStock = true;
        @Comment("Aura Acquirement Cost For Power Stock.")
        public double apAcquirement = 100_000.0;

        public QuirkBestowal() {
        }
    }

    public static class DangerSense extends ManasSubConfig {
        @Comment("Aura Acquirement Cost")
        public double apAcquirement = 400_000.0;
        @Comment("Skill Mastery Points")
        public double masteryPoints = 2_500.0;
        @Comment("Aura cost per activation")
        public double auraCost = 0.0;

        @Comment("Detect: Cooldown in seconds")
        public int detectCooldown = 0;
        @Comment("Detect: Dodge chance")
        public double dodgeChance = 60.0;
        @Comment("Detect: Dodge chance while mastered")
        public double dodgeChanceMastered = 80.0;
        @Comment("Detect: Dodge chance against dodge bypass while mastered")
        public double bypassDodgeChance = 50.0;

        @Comment("Perfect Dodge: Perfect dodge amount")
        public int perfectDodges = 6;
        @Comment("Perfect Dodge: Perfect dodge amount while mastered")
        public int perfectDodgesMastered = 12;
        @Comment("Perfect Dodge: Refill time in seconds after running out")
        public int perfectDodgeRefill = 60;

        public DangerSense() {
        }
    }

    public static class MuscleAugmentation extends ManasSubConfig {
        @Comment("Skill Mastery Points")
        public double masteryPoints = 2_500.0;
        @Comment("Mastery needed for muscle overload modes")
        public double overloadUnlockMastery = 0.75;
        @Comment("Aura cost per activation")
        public double auraCost = 750.0;

        @Comment("Muscle Mass: Armor per size gained")
        public double armorPerSize = 25.0;
        @Comment("Muscle Mass: Knockback resistance per size gained")
        public double knockbackResistancePerSize = 0.1;
        @Comment("Muscle Mass: Max health bonus per size")
        public double healthPerSize = 1.0;
        @Comment("Muscle Mass: Reach per size")
        public double reachPerSize = 2.0;

        @Comment("Muscle Enhancement: Cooldown in seconds")
        public int enhancementCooldown = 0;
        @Comment("Muscle Enhancement: Size gained per tick")
        public double growthPerTick = 0.02;
        @Comment("Muscle Enhancement: Max size")
        public double maxSize = 1.5;
        @Comment("Muscle Enhancement: Max size with mastery")
        public double maxSizeMastered = 2.0;
        @Comment("Muscle Enhancement: Bonus melee damage per size gained")
        public double damagePerSize = 200.0;

        @Comment("Muscle Overload Strike: Cooldown in seconds")
        public int strikeModeCooldown = 5;
        @Comment("Muscle Overload: Strike max damage multiplier")
        public double strikeMaxOutput = 3.0;
        @Comment("Muscle Overload: Strike speed reduction")
        public double strikeSpeedPenalty = 0.7;

        @Comment("Muscle Overload Shield: Cooldown in seconds")
        public int shieldModeCooldown = 0;
        @Comment("Muscle Overload: Shield melee damage reduction")
        public double shieldReduction = 0.8;
        @Comment("Muscle Overload: Shield cooldown in seconds after blocking")
        public int shieldCooldown = 7;

        public MuscleAugmentation() {
        }
    }

    public static class FatAbsorption extends ManasSubConfig {
        @Comment("Skill Mastery Points")
        public double masteryPoints = 2_500.0;
        @Comment("Aura cost per activation")
        public double auraCost = 200.0;

        @Comment("Fat Stock: Fat gained per saturation")
        public double fatPerSaturation = 1.0;
        @Comment("Fat Stock: Armor per fat")
        public double armorPerFat = 0.02;
        @Comment("Fat Stock: Max armor")
        public double maxArmor = 20.0;
        @Comment("Fat Stock: Knockback resistance per fat")
        public double knockbackResistancePerFat = 0.0005;
        @Comment("Fat Stock: Max knockback resistance")
        public double maxKnockbackResistance = 1.0;
        @Comment("Fat Stock: Damage reduction per fat")
        public double damageReductionPerFat = 0.0002;
        @Comment("Fat Stock: Max damage reduction")
        public double maxDamageReduction = 0.5;
        @Comment("Fat Stock: Fat lost per damage taken")
        public double damageFatLoss = 0.25;
        @Comment("Fat Stock: Fat needed for max torso size")
        public double torsoMaxFat = 1_000.0;
        @Comment("Fat Stock: Torso width at max size")
        public double torsoMaxWidth = 2.4;
        @Comment("Fat Stock: Torso depth at max size")
        public double torsoMaxDepth = 4.0;

        @Comment("Restrain: Cooldown in seconds")
        public int restrainCooldown = 5;
        @Comment("Restrain: Fat needed")
        public double restrainFat = 100.0;
        @Comment("Restrain: Range")
        public double restrainRange = 0.5;

        @Comment("Shield into Spear: Cooldown in seconds")
        public int spearCooldown = 5;
        @Comment("Shield into Spear: Bonus damage per fat")
        public double spearDamagePerFat = 1.0;
        @Comment("Shield into Spear: Fat needed to degrade resistances")
        public double spearResistanceFat = 1_000.0;
        @Comment("Shield into Spear: Fat needed to degrade nullifications")
        public double spearNullificationFat = 7_000.0;
        @Comment("Shield into Spear: Fat needed to ignore resistances and nullifications")
        public double spearIgnoreFat = 15_000.0;

        @Comment("BMI Check: Cooldown in seconds")
        public int bmiCooldown = 0;

        public FatAbsorption() {
        }
    }

    public static class QuadArms extends ManasSubConfig {
        @Comment("Skill Mastery Points")
        public double masteryPoints = 2_500.0;
        @Comment("Aura cost per activation")
        public double auraCost = 0.0;

        @Comment("Mining Efficiency: Mining speed multiplier")
        public double miningSpeedMultiplier = 2.0;
        @Comment("Mining Efficiency: Swim speed bonus")
        public double swimSpeedBonus = 0.15;

        @Comment("Double Impact: Ticks before 2nd attack")
        public int doubleImpactDelay = 5;

        @Comment("Hold: Cooldown in seconds")
        public int holdCooldown = 2;
        @Comment("Hold: Grab range")
        public double holdRange = 2.0;
        @Comment("Hold: Distance the grabbed entity is held")
        public double holdDistance = 1.5;

        public QuadArms() {
        }
    }

    public static class ImpactRecoil extends ManasSubConfig {
        @Comment("Skill Mastery Points")
        public double masteryPoints = 2_500.0;
        @Comment("Aura cost per activation")
        public double auraCost = 0.0;

        @Comment("Impact Recoil: Physical damage reduction")
        public double damageReduction = 0.5;
        @Comment("Impact Recoil: Physical damage reflected")
        public double recoilPercent = 0.5;

        public ImpactRecoil() {
        }
    }

    public static class WeatherManipulation extends ManasSubConfig  {
        @Comment("Skill Mastery Points")
        public double masteryPoints = 2_500.0;
        @Comment("Aura cost per activation")
        public double auraCost = 500.0;

        @Comment("Elemental Damage: Water, wind, and lightning damage boost")
        public double elementalBoost = 3.5;
        @Comment("Elemental Resistance: Water and wind resistance")
        public double elementalResistance = 0.5;

        @Comment("Lightning Strike: Cooldown in seconds")
        public int strikeCooldown = 5;
        @Comment("Lightning Strike: Range")
        public double strikeRange = 30.0;
        @Comment("Lightning Strike: Damage")
        public double strikeDamage = 50.0;
        @Comment("Lightning Strike: Damage with mastery")
        public double strikeDamageMastered = 75.0;

        @Comment("Summon Storm: Cooldown in seconds")
        public int stormCooldown = 15;
        @Comment("Summon Storm: Radius")
        public double stormRadius = 10.0;
        @Comment("Summon Storm: Radius with mastery")
        public double stormRadiusMastered = 20.0;
        @Comment("Summon Storm: Damage per bolt")
        public double stormDamage = 100.0;
        @Comment("Summon Storm: Damage per bolt with mastery")
        public double stormDamageMastered = 150.0;
        @Comment("Summon Storm: Ticks between the two bolts")
        public int stormBoltDelay = 10;

        @Comment("Bolt Charge: Cooldown in seconds")
        public int boltChargeCooldown = 20;
        @Comment("Bolt Charge: Charge time in seconds")
        public int chargeSeconds = 10;
        @Comment("Bolt Charge: Charge time in seconds with mastery")
        public int chargeSecondsMastered = 5;
        @Comment("Bolt Charge: Range")
        public double chargeRange = 45.0;
        @Comment("Bolt Charge: Damage of the lightning striking around the user while charging")
        public double chargeStrikeDamage = 50.0;
        @Comment("Bolt Charge: Damage of the lightning striking around the user while charging, with mastery")
        public double chargeStrikeDamageMastered = 75.0;
        @Comment("Bolt Charge: Damage per bolt")
        public double barrageDamage = 200.0;
        @Comment("Bolt Charge: Damage per bolt with mastery")
        public double barrageDamageMastered = 300.0;
        @Comment("Bolt Charge: Barrage length in seconds")
        public int barrageSeconds = 4;
        @Comment("Bolt Charge: Barrage length in seconds with mastery")
        public int barrageSecondsMastered = 8;
        @Comment("Bolt Charge: Ticks between barrage bolts")
        public int barrageInterval = 10;

        @Comment("Summon Tornado: Cooldown in seconds")
        public int tornadoCooldown = 30;
        @Comment("Summon Tornado: Tornadoes summoned")
        public int tornadoCount = 1;
        @Comment("Summon Tornado: Tornadoes summoned with mastery")
        public int tornadoCountMastered = 2;
        @Comment("Summon Tornado: Seconds the tornadoes last")
        public int tornadoSeconds = 10;
        @Comment("Summon Tornado: Wind damage dealt every second to anything caught in a tornado")
        public double tornadoDamage = 225.0;
        @Comment("Summon Tornado: Wind damage dealt every second with mastery")
        public double tornadoDamageMastered = 450.0;
        @Comment("Summon Tornado: Radius a tornado sucks entities in from")
        public double tornadoPullRadius = 12.0;
        @Comment("Summon Tornado: Radius of a tornado's damaging core")
        public double tornadoCoreRadius = 3.0;
        @Comment("Summon Tornado: Pull strength")
        public double tornadoPull = 0.12;
        @Comment("Summon Tornado: Speed the tornadoes drift forward per tick")
        public double tornadoSpeed = 0.15;
        @Comment("Summon Tornado: Blocks in front of the user the tornadoes form")
        public double tornadoDistance = 8.0;
        @Comment("Summon Tornado: Blocks between tornadoes when more than one is summoned")
        public double tornadoSpacing = 10.0;
        @Comment("Summon Tornado: Tornado size")
        public double tornadoSize = 0.6;

        public WeatherManipulation() {
        }
    }

    public static class Strongarm extends ManasSubConfig {
        @Comment("Skill Mastery Points")
        public double masteryPoints = 2_500.0;
        @Comment("Aura cost per activation")
        public double auraCost = 500.0;

        @Comment("Rotation: Max rotations")
        public int maxRotations = 250;
        @Comment("Rotation: Max rotations while mastered")
        public int maxRotationsMastered = 500;
        @Comment("Rotation: Seconds between punches before rotations are lost")
        public int rotationTimeout = 5;
        @Comment("Rotation: Rotations lost per second")
        public int rotationLoss = 5;

        @Comment("Rotation Increase: Physical damage bonus % per rotation")
        public double damagePerRotation = 0.005;
        @Comment("Rotation Increase: Physical damage bonus % per rotation while mastered")
        public double damagePerRotationMastered = 0.01;

        @Comment("Rotation Bypass: Rotations needed for physical attack degredation")
        public int bypassRotations = 250;

        @Comment("Enhanced Physical: Bonus physical damage while toggled")
        public double enhancedDamage = 15.0;
        @Comment("Enhanced Physical: Bonus physical damage while toggled and mastered")
        public double enhancedDamageMastered = 30.0;

        @Comment("Strongarm Moves: Stun length in ticks after each hit")
        public int moveStunTicks = 10;

        @Comment("Flurry: Cooldown in seconds")
        public int flurryCooldown = 12;
        @Comment("Flurry: Punch amount")
        public int flurryPunches = 10;
        @Comment("Flurry: Punch amount while mastered")
        public int flurryPunchesMastered = 20;
        @Comment("Flurry: Length in seconds")
        public double flurrySeconds = 2.0;
        @Comment("Flurry: Length in seconds while mastered")
        public double flurrySecondsMastered = 4.0;
        @Comment("Flurry: Melee damage multiplier")
        public double flurryDamage = 1.2;

        @Comment("Bullet Punches: Cooldown in seconds")
        public int bulletCooldown = 15;
        @Comment("Bullet Punches: Lunge distance")
        public double bulletLungeDistance = 4.5;
        @Comment("Bullet Punches: Punch amount")
        public int bulletPunches = 6;
        @Comment("Bullet Punches: Punch amount while mastered")
        public int bulletPunchesMastered = 12;
        @Comment("Bullet Punches: Length in seconds")
        public double bulletSeconds = 2.0;
        @Comment("Bullet Punches: Length in seconds while mastered")
        public double bulletSecondsMastered = 3.0;
        @Comment("Bullet Punches: Melee damage multiplier")
        public double bulletDamage = 1.8;
        @Comment("Bullet Punches: Rotations gained per hit")
        public int bulletRotations = 2;

        @Comment("Quick Draw: Cooldown in seconds")
        public int quickDrawCooldown = 15;
        @Comment("Quick Draw: Counter window in seconds")
        public double quickDrawWindow = 1.5;
        @Comment("Quick Draw: Counter window in seconds while mastered")
        public double quickDrawWindowMastered = 3.0;
        @Comment("Quick Draw: Punch amount")
        public int quickDrawPunches = 5;
        @Comment("Quick Draw: Punch amount while mastered")
        public int quickDrawPunchesMastered = 10;
        @Comment("Quick Draw: Ticks between punches")
        public int quickDrawInterval = 2;
        @Comment("Quick Draw: Melee damage multiplier")
        public double quickDrawDamage = 0.75;
        @Comment("Quick Draw: Stun length in seconds")
        public int quickDrawStun = 3;
        @Comment("Quick Draw: Stun length in seconds while mastered")
        public int quickDrawStunMastered = 5;

        public Strongarm() {
        }
    }

    public static class KineticBooster extends ManasSubConfig {
        @Comment("Skill Mastery Points")
        public double masteryPoints = 2_500.0;
        @Comment("Aura cost per activation")
        public double auraCost = 100.0;

        @Comment("Increase: Max output level")
        public int maxLevel = 10;
        @Comment("Increase: Physical damage added per level")
        public double outputDamage = 5.0;
        @Comment("Increase: Physical damage added per level while mastered")
        public double outputDamageMastered = 10.0;
        @Comment("Increase: Armor added per level")
        public double outputArmor = 1.5;
        @Comment("Increase: Armor added per level while mastered")
        public double outputArmorMastered = 3.0;

        public KineticBooster() {
        }
    }

    public static class SpringlikeLimbs extends ManasSubConfig {
        @Comment("Skill Mastery Points")
        public double masteryPoints = 2_500.0;
        @Comment("Aura cost per activation")
        public double auraCost = 100.0;

        @Comment("Energy: Max energy")
        public double maxEnergy = 150.0;
        @Comment("Energy: Max energy while mastered")
        public double maxEnergyMastered = 300.0;

        @Comment("Store Arms: Energy stored per physical attack")
        public double armEnergyPerAttack = 2.0;

        @Comment("Store Legs: Energy stored per crouch or jump")
        public double legEnergyPerMove = 1.0;
        @Comment("Store Legs: Fall damage reduction, the reduced damage is stored as energy")
        public double fallReduction = 0.75;

        @Comment("Coil Efficiency: % of energy taken away from moves that use energy")
        public double coilEfficiencyReduction = 0.5;

        @Comment("Spring Punch: Cooldown in seconds")
        public int springPunchCooldown = 6;
        @Comment("Spring Punch: Damage bonus % per energy used")
        public double springPunchDamage = 0.005;
        @Comment("Spring Punch: Damage bonus per energy used while mastered")
        public double springPunchDamageMastered = 0.01;

        @Comment("Super Jump: Cooldown in seconds")
        public int superJumpCooldown = 3;
        @Comment("Super Jump: Jump height bonus")
        public double superJumpHeight = 4.0;
        @Comment("Super Jump: Energy used per jump")
        public double superJumpCost = 5.0;

        @Comment("Hammer Drop: Aura cost")
        public double hammerDropAuraCost = 200.0;
        @Comment("Hammer Drop: Cooldown in seconds")
        public int hammerDropCooldown = 8;
        @Comment("Hammer Drop: Blocks the user springs up")
        public double hammerDropHeight = 8.0;
        @Comment("Hammer Drop: Radius of the slam")
        public double hammerDropRadius = 5.0;
        @Comment("Hammer Drop: Damage per energy stored")
        public double hammerDropDamage = 1.0;
        @Comment("Hammer Drop: Energy stored on landing")
        public double hammerDropEnergy = 20.0;

        @Comment("Rebound: Aura cost")
        public double reboundAuraCost = 150.0;
        @Comment("Rebound: Cooldown in seconds")
        public int reboundCooldown = 12;
        @Comment("Rebound: Seconds the counter window lasts")
        public double reboundSeconds = 3.0;
        @Comment("Rebound: Seconds the counter window lasts with mastery")
        public double reboundSecondsMastered = 5.0;
        @Comment("Rebound: Energy stored per damage absorbed")
        public double reboundEnergy = 1.0;
        @Comment("Rebound: Energy stored per damage absorbed with mastery")
        public double reboundEnergyMastered = 2.0;

        @Comment("Coil Dash: Aura cost")
        public double coilDashAuraCost = 150.0;
        @Comment("Coil Dash: Cooldown in seconds")
        public int coilDashCooldown = 6;
        @Comment("Coil Dash: Distance with almost no energy")
        public double coilDashMinDistance = 8.0;
        @Comment("Coil Dash: Distance added per energy used")
        public double coilDashDistance = 0.15;
        @Comment("Coil Dash: Farthest distance")
        public double coilDashMaxDistance = 45.0;
        @Comment("Coil Dash: Up tilt added to the dash")
        public double coilDashLift = 0.15;
        @Comment("Coil Dash: Damage per block per second of speed")
        public double coilDashDamage = 2.0;

        @Comment("Spring Cannon: Aura cost")
        public double springCannonAuraCost = 300.0;
        @Comment("Spring Cannon: Cooldown in seconds")
        public int springCannonCooldown = 15;
        @Comment("Spring Cannon: Size of the shockwave")
        public double springCannonSize = 16.0;
        @Comment("Spring Cannon: Size of the shockwave with mastery")
        public double springCannonSizeMastered = 32.0;
        @Comment("Spring Cannon: Damage per energy used")
        public double springCannonDamage = 1.5;

        @Comment("Mastery: Energy built up every second while toggled on")
        public double energyPerSecondMastered = 4.0;

        public SpringlikeLimbs() {
        }
    }

    public static class AbsorbAndRelease extends ManasSubConfig {
        @Comment("Skill Mastery Points")
        public double masteryPoints = 2_500.0;
        @Comment("Aura cost per activation")
        public double auraCost = 250.0;

        @Comment("Absorb: Absorbed damage multiplier")
        public double absorbMultiplier = 1.15;
        @Comment("Absorb: Absorbed damage multiplier while mastered")
        public double absorbMultiplierMastered = 2.3;
        @Comment("Absorb: Max stored damage")
        public double maxStored = 2_000.0;
        @Comment("Absorb: Max stored damage while mastered")
        public double maxStoredMastered = 4_000.0;
        @Comment("Absorb: Stored damage only shows once it reaches this percentage of the max")
        public double visibleThreshold = 0.15;

        @Comment("Release: Cooldown in seconds")
        public int releaseCooldown = 10;
        @Comment("Release: Radius, damage is split between all targets")
        public double releaseRadius = 12.0;
        @Comment("Release: Radius while mastered")
        public double releaseRadiusMastered = 24.0;
        @Comment("Release: Released damage taken by the user")
        public double releaseSelfDamage = 0.25;
        @Comment("Release: Released damage taken by the user while mastered")
        public double releaseSelfDamageMastered = 0.125;

        @Comment("Stored: Cooldown in seconds")
        public int storedCooldown = 0;

        public AbsorbAndRelease() {
        }
    }

    public static class Rupture extends ManasSubConfig {
        @Comment("Skill Mastery Points")
        public double masteryPoints = 2_500.0;
        @Comment("Aura cost per activation")
        public double auraCost = 1000.0;

        @Comment("Cooldown in seconds")
        public int activationCooldown = 180;
        @Comment("Rupture: Charge time in seconds")
        public int chargeSeconds = 5;
        @Comment("Rupture: Radius ")
        public double radius = 12.5;
        @Comment("Rupture: Radius  while mastered")
        public double radiusMastered = 25.0;
        @Comment("Rupture: Damage multiplier on current health, split between four directions")
        public double healthMultiplier = 3.0;
        @Comment("Rupture: Damage multiplier on current health while mastered")
        public double healthMultiplierMastered = 4.0;
        @Comment("Rupture: Chance to take no damage from activating it")
        public double surviveChance = 0.25;
        @Comment("Rupture: Chance to take no damage from activating it while mastered")
        public double surviveChanceMastered = 0.5;

        @Comment("Arm Rupture: Aura cost")
        public double armAuraCost = 300.0;
        @Comment("Arm Rupture: Cooldown in seconds")
        public int armCooldown = 5;
        @Comment("Arm Rupture: % of max health it takes to use")
        public double armHealthCost = 1.0 / 7.0;
        @Comment("Arm Rupture: Damage multiplier based on max health")
        public double armHealthMultiplier = 1.5;
        @Comment("Arm Rupture: Damage multiplier based on max health while mastered")
        public double armHealthMultiplierMastered = 2.0;
        @Comment("Arm Rupture: Radius the rupture hits")
        public double armRadius = 10.0;
        @Comment("Arm Rupture: Speed the arm moves at")
        public double armSpeed = 40.0;
        @Comment("Arm Rupture: Seconds before it ruptures mid-air")
        public double armSeconds = 3.0;
        @Comment("Arm Rupture: Seconds for a ruptured arm to grow back")
        public double armRegrowSeconds = 200.0;
        @Comment("Arm Rupture: Seconds with Self Regeneration")
        public double armRegrowSecondsSelfRegeneration = 100.0;
        @Comment("Arm Rupture: Seconds with Ultraspeed Regeneration")
        public double armRegrowSecondsUltraspeedRegeneration = 33.0;
        @Comment("Arm Rupture: Seconds with Infinite Regeneration")
        public double armRegrowSecondsInfiniteRegeneration = 8.0;

        public Rupture() {
        }
    }

    public static class Burst extends ManasSubConfig {
        @Comment("Skill Mastery Points")
        public double masteryPoints = 2_500.0;
        @Comment("Body Burst: Aura cost")
        public double auraCost = 1000.0;

        @Comment("Body Burst: Cooldown in seconds")
        public int activationCooldown = 180;
        @Comment("Body Burst: Radius ")
        public double radius = 15.0;
        @Comment("Body Burst: Radius while mastered")
        public double radiusMastered = 25.0;
        @Comment("Body Burst: Damage multiplier based on max health")
        public double healthMultiplier = 3.0;
        @Comment("Body Burst: Damage multiplier based on max health while mastered")
        public double healthMultiplierMastered = 4.0;
        @Comment("Burst: Explosions break blocks")
        public boolean breakBlocks = true;
        @Comment("Body Burst: Chance to take no damage from activating it")
        public double surviveChance = 0.25;
        @Comment("Body Burst: Chance to take no damage from activating it while mastered")
        public double surviveChanceMastered = 0.5;

        @Comment("Regenerating Body: Seconds for a limb lost to Burst to grow back")
        public double regrowSeconds = 200.0;
        @Comment("Regenerating Body: Seconds with Self Regeneration")
        public double regrowSecondsSelfRegeneration = 100.0;
        @Comment("Regenerating Body: Seconds with Ultraspeed Regeneration")
        public double regrowSecondsUltraspeedRegeneration = 33.0;
        @Comment("Regenerating Body: Seconds with Infinite")
        public double regrowSecondsInfiniteRegeneration = 8.0;

        @Comment("Suicide Burst: Aura cost")
        public double suicideAuraCost = 500.0;
        @Comment("Suicide Burst: Cooldown in seconds")
        public int suicideCooldown = 30;
        @Comment("Suicide Burst: % of max health the burst takes")
        public double suicideHealthCost = 0.0;
        @Comment("Suicide Burst: Launch speed")
        public double suicideSpeed = 75.0;
        @Comment("Suicide Burst: Damage multiplier based on max health for each limb")
        public double suicideHealthMultiplier = 1.5;
        @Comment("Suicide Burst: Damage multiplier based on max health for each limb while mastered")
        public double suicideHealthMultiplierMastered = 2.0;

        public Burst() {
        }
    }

    public static class LifeForce extends ManasSubConfig {
        @Comment("Skill Mastery Points")
        public double masteryPoints = 2_500.0;

        @Comment("Health Multiplier")
        public int HPBonus = 3;
        @Comment("Spiritual Health Multiplier")
        public int SHPBonus = 3;
        @Comment("Regen Multiplier")
        public int regenBonus = 3;
        @Comment("Slowness Level")
        public int slownessLevel = 2;

        public LifeForce() {
        }
    }

    public static class Multiplier extends ManasSubConfig {
        @Comment("Skill Mastery Points")
        public double masteryPoints = 2_500.0;
        @Comment("Aura cost per activation")
        public double auraCost = 100.0;

        @Comment("Increase: Max output level")
        public int maxLevel = 10;
        @Comment("Increase: Physical damage multiplier per level")
        public double multiplierPerLevel = 0.05;
        @Comment("Increase: Physical damage multiplier per level while mastered")
        public double multiplierPerLevelMastered = 0.10;
        @Comment("Increase: Armor multiplier per level")
        public double armorPerLevel = 0.025;
        @Comment("Increase: Armor multiplier per level while mastered")
        public double armorPerLevelMastered = 0.05;

        @Comment("Attribute Multiplier: Elemental boost added")
        public double elementBoost = 1.0;
        @Comment("Attribute Multiplier: Frost Glacier range and size multiplier")
        public double glacierMultiplier = 1.5;
        @Comment("Attribute Multiplier: Springlike Limbs passive energy multiplier")
        public double springEnergyMultiplier = 1.5;

        public Multiplier() {
        }
    }

    public static class Mole extends ManasSubConfig {
        @Comment("Skill Mastery Points")
        public double masteryPoints = 2_500.0;
        @Comment("Tunnel: Aura cost per activation")
        public double auraCost = 200.0;
        @Comment("Tunnel: Cooldown in seconds")
        public int tunnelCooldown = 0;
        @Comment("Tunnel: Movement speed bonus while tunneling")
        public double tunnelSpeedBonus = 0.5;

        @Comment("Ore Affinity: Highlight range ")
        public int oreRange = 32;
        @Comment("Fortune levels added to when mining")
        public int fortuneBonus = 2;

        public Mole() {
        }
    }

    public static class ShockAbsorption extends ManasSubConfig {
        @Comment("Skill Mastery Points")
        public double masteryPoints = 2_500.0;
        @Comment("Aura cost to toggle on")
        public double auraCost = 0.0;

        @Comment("Physical damage reduction")
        public double damageReduction = 0.15;
        @Comment("Physical damage reduction while mastered")
        public double damageReductionMastered = 0.30;

        @Comment("Rebound Attack: % of the last absorbed attack's damage added to physical attack damage")
        public double reboundShare = 0.25;
        @Comment("Rebound Attack: % added while mastered")
        public double reboundShareMastered = 0.5;

        public ShockAbsorption() {
        }
    }

    public static class Telekinesis extends ManasSubConfig {
        @Comment("Skill Mastery Points")
        public double masteryPoints = 2_500.0;
        @Comment("Aura cost per activation")
        public double auraCost = 200.0;
        @Comment("Throw: Cooldown in seconds")
        public int throwCooldown = 3;
        @Comment("Multi-Throw: Cooldown in seconds")
        public int multiThrowCooldown = 8;
        @Comment("Boulder: Cooldown in seconds")
        public int boulderCooldown = 10;
        @Comment("Wall: Cooldown in seconds once the wall comes down")
        public int wallCooldown = 12;

        @Comment("Throw: Radius to pick up blocks from")
        public int pickupRadius = 4;
        @Comment("Throw: Range to grab the block being looked at")
        public double targetRange = 10.0;
        @Comment("Throw: Seconds blocks can be held before they fall")
        public int heldSeconds = 30;
        @Comment("Throw: Target range")
        public double throwRange = 30.0;
        @Comment("Throw: Max block speed per tick")
        public double throwSpeed = 1.6;
        @Comment("Throw: Base damage per block")
        public double baseDamage = 10.0;
        @Comment("Throw: Base damage per block with mastery")
        public double baseDamageMastered = 15.0;
        @Comment("Multi-Throw: Max blocks picked up")
        public int multiThrowMin = 6;
        @Comment("Multi-Throw: Max blocks picked up")
        public int multiThrowMax = 10;
        @Comment("Multi-Throw: Ticks between each block being thrown")
        public int multiThrowInterval = 3;
        @Comment("Boulder: Max blocks gathered")
        public int boulderMin = 4;
        @Comment("Boulder: Max blocks gathered")
        public int boulderMax = 6;
        @Comment("Boulder: Max blocks gathered with mastery")
        public int boulderMinMastered = 8;
        @Comment("Boulder: Max blocks gathered with mastery")
        public int boulderMaxMastered = 12;
        @Comment("Boulder: Speed  per tick")
        public double boulderSpeed = 1.2;
        @Comment("Wall: Blocks gathered into the wall")
        public int wallBlocks = 9;

        public Telekinesis() {
        }
    }

    public static class Scanning extends ManasSubConfig {
        @Comment("Skill Mastery Points")
        public double masteryPoints = 2_500.0;
        @Comment("Aura cost per activation")
        public double auraCost = 100.0;
        @Comment("Scan: Cooldown in seconds")
        public int scanCooldown = 0;
        @Comment("Lock On: Cooldown in seconds")
        public int lockOnCooldown = 2;

        @Comment("Scan: Range entities are scanned at")
        public double scanRange = 40.0;
        @Comment("Lock On: Range before lock on ends")
        public double lockOnRange = 70.0;
        @Comment("Lock On: Range before lock on ends, with mastery")
        public double lockOnRangeMastered = 105.0;

        @Comment("On Target: Critical attack chance added while locked on")
        public double onTargetCritChance = 100.0;

        @Comment("Weakness Detection: Aura cost")
        public double weaknessAuraCost = 200.0;
        @Comment("Weakness Detection: Cooldown in seconds")
        public int weaknessCooldown = 15;
        @Comment("Weakness Detection: Seconds the weakness lasts")
        public int weaknessSeconds = 30;
        @Comment("Weakness Detection: Extra damage taken from the chosen type")
        public double weaknessDamage = 0.15;
        @Comment("Weakness Detection: Extra damage taken from the chosen type with mastery")
        public double weaknessDamageMastered = 0.3;

        public Scanning() {
        }
    }

    public static class Neutralization extends ManasSubConfig {
        @Comment("Skill Mastery Points")
        public double masteryPoints = 2_500.0;

        @Comment("Neutralize: Seconds quirks are shut off")
        public int neutralizeSeconds = 10;
        @Comment("Neutralize: Seconds quirks are shut off with mastery")
        public int neutralizeSecondsMastered = 15;

        public Neutralization() {
        }
    }

    public static class Infrared extends ManasSubConfig {
        @Comment("Skill Mastery Points")
        public double masteryPoints = 2_500.0;
        @Comment("Aura cost to turn it on")
        public double auraCost = 100.0;
        @Comment("Infrared: Cooldown in seconds")
        public int cooldown = 0;
        @Comment("Infrared: Range heat signatures are seen through walls")
        public double range = 64.0;
        @Comment("Infrared: Range with mastery")
        public double rangeMastered = 80.0;

        public Infrared() {
        }
    }

    public static class Attraction extends ManasSubConfig {
        @Comment("Skill Mastery Points")
        public double masteryPoints = 2_500.0;

        @Comment("Attract: Radius items and experience are pulled from")
        public double attractRadius = 10.0;
        @Comment("Attract: Radius with mastery")
        public double attractRadiusMastered = 20.0;
        @Comment("Attract: Speed  per tick")
        public double attractSpeed = 0.45;

        @Comment("Pull: Aura cost when it starts and every second after")
        public double pullAuraCost = 50.0;
        @Comment("Pull: Cooldown in seconds")
        public int pullCooldown = 3;
        @Comment("Pull: Range to find the nearest entity")
        public double pullRange = 16.0;
        @Comment("Pull: Strength  per tick")
        public double pullStrength = 0.4;
        @Comment("Pull: Strength with mastery")
        public double pullStrengthMastered = 0.8;
        @Comment("Pull: How strongly the target's running speed affects the pull")
        public double pullResistance = 1.0;

        @Comment("Object Crash: Aura cost per second")
        public double crashAuraCost = 300.0;
        @Comment("Object Crash: Cooldown in seconds")
        public int crashCooldown = 15;
        @Comment("Object Crash: Size the area grows each second")
        public double crashGrowth = 1.0;
        @Comment("Object Crash: Size the area grows each second with mastery")
        public double crashGrowthMastered = 3.0;
        @Comment("Object Crash: Max size of the area")
        public double crashMaxSize = 25.0;
        @Comment("Object Crash: Max size of the area with mastery")
        public double crashMaxSizeMastered = 50.0;
        @Comment("Object Crash: Blocks pulled in each second")
        public int crashBlocksPerSecond = 12;
        @Comment("Object Crash: Most blocks that can be held")
        public int crashMaxBlocks = 48;
        @Comment("Object Crash: Most blocks that can be held with mastery")
        public int crashMaxBlocksMastered = 96;
        @Comment("Object Crash: Damage per hardness of each block x speed in blocks per second")
        public double crashHardnessMultiplier = 2.0;
        @Comment("Object Crash: Damage per hardness of each block with mastery x speed in blocks per second")
        public double crashHardnessMultiplierMastered = 3.0;
        @Comment("Object Crash: Speed the blocks are shot out at")
        public double crashShotSpeed = 30.0;
        @Comment("Object Crash: Seconds the full size has to be held before collapsing into a black hole")
        public int collapseChargeSeconds = 5;
        @Comment("Object Crash: Width of the area the collapsed black hole absorbs")
        public double collapseSize = 75.0;
        @Comment("Object Crash: Gravity damage of the collapsed black hole's explosion")
        public double collapseDamage = 2_500.0;
        @Comment("Object Crash: Seconds the collapsed black hole absorbs blocks before exploding")
        public int collapseSeconds = 6;

        @Comment("Debris Orbit: Aura cost")
        public double orbitAuraCost = 200.0;
        @Comment("Debris Orbit: Cooldown in seconds")
        public int orbitCooldown = 20;
        @Comment("Debris Orbit: Blocks pulled in")
        public int orbitBlocks = 3;
        @Comment("Debris Orbit: Blocks pulled in with mastery")
        public int orbitBlocksMastered = 6;
        @Comment("Debris Orbit: Range blocks are pulled from")
        public double orbitRange = 6.0;
        @Comment("Debris Orbit: Seconds the blocks orbit")
        public int orbitSeconds = 35;
        @Comment("Debris Orbit: Hardness a block needs to be able to take more than one hit")
        public double orbitHardHardness = 50.0;
        @Comment("Debris Orbit: Hits a hard block can take")
        public int orbitHardHits = 3;

        @Comment("Miniature Black Hole: Aura cost")
        public double blackHoleAuraCost = 3_000.0;
        @Comment("Miniature Black Hole: Cooldown in seconds")
        public int blackHoleCooldown = 30;
        @Comment("Miniature Black Hole: Range before it expands")
        public double blackHoleRange = 48.0;
        @Comment("Miniature Black Hole: Speed")
        public double blackHoleSpeed = 30.0;
        @Comment("Miniature Black Hole: Width of the area it absorbs")
        public double blackHoleSize = 20.0;
        @Comment("Miniature Black Hole: Gravity damage of the explosion")
        public double blackHoleDamage = 500.0;
        @Comment("Miniature Black Hole: Seconds it absorbs blocks before exploding")
        public int blackHoleSeconds = 2;

        public Attraction() {
        }
    }

    public static class VibrationDetection extends ManasSubConfig {
        @Comment("Skill Mastery Points")
        public double masteryPoints = 2_500.0;
        @Comment("Aura cost to turn it on")
        public double auraCost = 100.0;
        @Comment("Detect: Cooldown in seconds")
        public int cooldown = 0;
        @Comment("Detect: Range vibrations are felt from")
        public double range = 128.0;
        @Comment("Detect: Range with mastery")
        public double rangeMastered = 192.0;
        @Comment("Earth Affinity: Earth boost added")
        public double earthAffinityBoost = 2.0;

        @Comment("Vibration Check: Aura cost, needs Vibrate")
        public double checkAuraCost = 300.0;
        @Comment("Vibration Check: Cooldown in seconds")
        public int checkCooldown = 10;
        @Comment("Vibration Check: Width of the square area ")
        public double checkSize = 25.0;
        @Comment("Vibration Check: Width of the square area  with mastery")
        public double checkSizeMastered = 50.0;
        @Comment("Vibration Check: Seconds everything caught stays marked")
        public int markSeconds = 10;

        public VibrationDetection() {
        }
    }

    public static class Vibrate extends ManasSubConfig {
        @Comment("Skill Mastery Points")
        public double masteryPoints = 2_500.0;

        @Comment("Vibration Redirection: Percentage of physical damage taken that is shrugged off")
        public double redirectionReduction = 0.15;
        @Comment("Vibration Control: Earth boost added")
        public double earthBoost = 1.0;

        @Comment("Earthquake: Aura cost")
        public double earthquakeAuraCost = 500.0;
        @Comment("Earthquake: Cooldown in seconds")
        public int earthquakeCooldown = 10;
        @Comment("Earthquake: Radius ")
        public double earthquakeRadius = 15.0;
        @Comment("Earthquake: Radius  with mastery")
        public double earthquakeRadiusMastered = 30.0;
        @Comment("Earthquake: Earth damage")
        public double earthquakeDamage = 50.0;
        @Comment("Earthquake: Earth damage with mastery")
        public double earthquakeDamageMastered = 100.0;
        @Comment("Earthquake: Seconds targets are stunned")
        public int earthquakeStunSeconds = 3;

        @Comment("Tremoring Earth: Aura cost")
        public double tremorAuraCost = 3_000.0;
        @Comment("Tremoring Earth: Cooldown in seconds")
        public int tremorCooldown = 20;
        @Comment("Tremoring Earth: Width of the square area ")
        public double tremorSize = 25.0;
        @Comment("Tremoring Earth: Width of the square area with mastery")
        public double tremorSizeMastered = 50.0;
        @Comment("Tremoring Earth: Earth damage")
        public double tremorDamage = 200.0;
        @Comment("Tremoring Earth: Earth damage with mastery")
        public double tremorDamageMastered = 400.0;
        @Comment("Tremoring Earth: Shatters the ground?")
        public boolean tremorBreaksBlocks = true;

        @Comment("Vibrate: Aura cost")
        public double vibrateAuraCost = 400.0;
        @Comment("Vibrate: Cooldown in seconds")
        public int vibrateCooldown = 10;
        @Comment("Vibrate: Reach ")
        public double vibrateRange = 3.0;
        @Comment("Vibrate: Seconds the target vibrates")
        public int vibrateSeconds = 2;
        @Comment("Vibrate: Damage dealt as soon as the hands touch the target")
        public double vibrateDamage = 50.0;
        @Comment("Vibrate: Damage dealt as soon as the hands touch the target with mastery")
        public double vibrateDamageMastered = 100.0;
        @Comment("Vibrate: % of the target's max health dealt over the vibration")
        public double vibrateMaxHealthDamage = 0.15;
        @Comment("Vibrate: % of the target's max health dealt over the vibration with mastery")
        public double vibrateMaxHealthDamageMastered = 0.3;

        @Comment("Targeted Tremor: Aura cost, needs Vibration Detection")
        public double targetedTremorAuraCost = 2_000.0;
        @Comment("Targeted Tremor: Cooldown in seconds")
        public int targetedTremorCooldown = 15;
        @Comment("Targeted Tremor: Earth damage")
        public double targetedTremorDamage = 400.0;
        @Comment("Targeted Tremor: Earth damage with mastery")
        public double targetedTremorDamageMastered = 800.0;
        @Comment("Targeted Tremor: Speed the tremor travels  per tick")
        public double targetedTremorSpeed = 1.5;

        public Vibrate() {
        }
    }

    public static class DupliArms extends ManasSubConfig {
        @Comment("Skill Mastery Points")
        public double masteryPoints = 2_500.0;

        @Comment("Damage each arm deals as a multiple of a normal arm's")
        public double armDamage = 1.5;

        @Comment("Extra Arms: % of an extra arm tool's mining speed added to yours")
        public double miningAssist = 0.5;
        @Comment("Extra Arms: Ticks between each extra arm's follow up hit")
        public int weaponAssistDelay = 3;

        @Comment("Arm Growth: Aura cost")
        public double armGrowthAuraCost = 100.0;
        @Comment("Arm Growth: Cooldown in seconds")
        public int armGrowthCooldown = 1;
        @Comment("Arm Growth: Most arms that can be grown")
        public int maxArms = 2;
        @Comment("Arm Growth: Most arms that can be grown with mastery")
        public int maxArmsMastered = 4;

        @Comment("Arm Block: Aura cost")
        public double armBlockAuraCost = 100.0;
        @Comment("Arm Block: Cooldown in seconds")
        public int armBlockCooldown = 2;
        @Comment("Arm Block and Backpack Carry: Cooldown in seconds after the arms are destroyed")
        public int armBlockBrokenCooldown = 10;
        @Comment("Arm Block and Backpack Carry: Arm durability as a % of max HP")
        public double armBlockDurability = 0.5;
        @Comment("Arm Block and Backpack Carry: % of durability recovered per second while the arms rest")
        public double armBlockRegen = 0.05;

        @Comment("Octoblow: Aura cost")
        public double octoblowAuraCost = 800.0;
        @Comment("Octoblow: Cooldown in seconds")
        public int octoblowCooldown = 25;
        @Comment("Octoblow: Range ")
        public double octoblowRange = 4.0;
        @Comment("Octoblow: Hits from each arm")
        public int octoblowHits = 1;
        @Comment("Octoblow: Hits from each arm with mastery")
        public int octoblowHitsMastered = 2;

        @Comment("Octospansion: Aura cost")
        public double octospansionAuraCost = 1_500.0;
        @Comment("Octospansion: Cooldown in seconds")
        public int octospansionCooldown = 40;
        @Comment("Octospansion: Range ")
        public double octospansionRange = 5.0;
        @Comment("Octospansion: Arms in the huge arm")
        public int octospansionArms = 8;
        @Comment("Octospansion: Arms in the huge arm with mastery")
        public int octospansionArmsMastered = 16;
        @Comment("Octospansion: Knockback strength")
        public double octospansionKnockback = 3.0;

        @Comment("Backpack Carry: Aura cost")
        public double carryAuraCost = 100.0;
        @Comment("Backpack Carry: Cooldown in seconds")
        public int carryCooldown = 2;
        @Comment("Backpack Carry: Grab range")
        public double carryRange = 3.0;
        @Comment("Backpack Carry: Largest size that can be carried")
        public double carryMaxSize = 3.0;

        public DupliArms() {
        }
    }

    public static class BodyMorph extends ManasSubConfig {
        @Comment("Skill Mastery Points")
        public double masteryPoints = 2_500.0;

        @Comment("Enhanced Body: Size added")
        public double sizeBonus = 0.5;
        @Comment("Enhanced Body: Armor added")
        public double armorBonus = 15.0;
        @Comment("Enhanced Body: Melee damage added")
        public double meleeBonus = 15.0;
        @Comment("Enhanced Body: Reach per size")
        public double reachPerSize = 1.0;

        @Comment("Smash: Aura cost")
        public double smashAuraCost = 400.0;
        @Comment("Smash: Cooldown in seconds")
        public int smashCooldown = 10;
        @Comment("Smash: Width of the square area hit")
        public double smashSize = 5.0;
        @Comment("Smash: Width of the square area hit with mastery")
        public double smashSizeMastered = 10.0;
        @Comment("Smash: Damage")
        public double smashDamage = 30.0;
        @Comment("Smash: Damage with mastery")
        public double smashDamageMastered = 60.0;
        @Comment("Smash: % of physical damage dealt")
        public double smashDamagePercent = 0.25;

        @Comment("Grab: Aura cost")
        public double grabAuraCost = 300.0;
        @Comment("Grab: Cooldown in seconds")
        public int grabCooldown = 5;
        @Comment("Grab: Grab range")
        public double grabRange = 4.0;
        @Comment("Grab: Farthest a throw can be aimed ")
        public double throwDistance = 50.0;
        @Comment("Grab: Farthest a throw can be aimed  with mastery")
        public double throwDistanceMastered = 100.0;
        @Comment("Grab: Throw speed  per tick, only raised when the aimed area is too far for it")
        public double throwSpeed = 1.2;
        @Comment("Grab: Damage a thrown target takes when it hits a block")
        public double throwImpactDamage = 25.0;
        @Comment("Grab: Damage a thrown target takes when it hits a block, with mastery")
        public double throwImpactDamageMastered = 50.0;
        @Comment("Grab: Blocks in a rock chunk")
        public int rockBlocks = 8;
        @Comment("Grab: Rock damage before the hardness of its blocks is added")
        public double rockDamage = 15.0;
        @Comment("Grab: Rock damage with mastery before the hardness of its blocks is added")
        public double rockDamageMastered = 30.0;

        @Comment("Squeeze: Aura cost")
        public double squeezeAuraCost = 500.0;
        @Comment("Squeeze: Cooldown in seconds")
        public int squeezeCooldown = 15;
        @Comment("Squeeze: Most seconds squeeze can last")
        public int squeezeSeconds = 5;
        @Comment("Squeeze: Damage per second")
        public double squeezeDamage = 25.0;
        @Comment("Squeeze: Damage per second with mastery")
        public double squeezeDamageMastered = 50.0;
        @Comment("Squeeze: % of physical damage dealt")
        public double squeezeDamagePercent = 0.15;

        public BodyMorph() {
        }
    }

    public static class ExtraArms extends ManasSubConfig {
        @Comment("Skill Mastery Points")
        public double masteryPoints = 2_500.0;

        @Comment("Arms in the back of the head: Largest hit countered, as a % of max HP")
        public double counterThreshold = 0.15;
        @Comment("Arms in the back of the head: % of melee damage the counter punch deals")
        public double counterDamage = 1.0 / 3.0;
        @Comment("Arms in the back of the head: Reach of the counter punch")
        public double counterRange = 4.0;
        @Comment("Arms in the back of the head: Ticks between counters")
        public int counterCooldown = 10;

        @Comment("Wall Climb: Aura cost to start climbing")
        public double wallClimbAuraCost = 50.0;

        public ExtraArms() {
        }
    }

    public static class Tail extends ManasSubConfig {
        @Comment("Skill Mastery Points")
        public double masteryPoints = 2_500.0;

        @Comment("Tail Catch: Fall damage reduction")
        public double fallReduction = 0.25;
        @Comment("Tail HP as a % of max HP")
        public double tailHealth = 0.25;
        @Comment("Seconds every tail move is disabled after the tail is broken")
        public int tailBrokenSeconds = 30;

        @Comment("Tail Whip: Aura cost")
        public double whipAuraCost = 200.0;
        @Comment("Tail Whip: Cooldown in seconds")
        public int whipCooldown = 4;
        @Comment("Tail Whip: Range")
        public double whipRange = 3.5;
        @Comment("Tail Whip: Damage added to melee damage")
        public double whipDamage = 15.0;
        @Comment("Tail Whip: Damage added to melee damage with mastery")
        public double whipDamageMastered = 30.0;
        @Comment("Tail Whip: Sideways knockback speed")
        public double whipKnockback = 1.4;
        @Comment("Tail Whip: Extra damage when the target hits a wall")
        public double wallDamage = 25.0;

        @Comment("Spiral Hit: Aura cost")
        public double spiralAuraCost = 300.0;
        @Comment("Spiral Hit: Cooldown in seconds")
        public int spiralCooldown = 8;
        @Comment("Spiral Hit: Radius")
        public double spiralRadius = 2.0;
        @Comment("Spiral Hit: Radius with mastery")
        public double spiralRadiusMastered = 4.0;
        @Comment("Spiral Hit: Damage added to melee damage")
        public double spiralDamage = 30.0;
        @Comment("Spiral Hit: Damage added to melee damage with mastery")
        public double spiralDamageMastered = 60.0;

        @Comment("Tail Leap: Aura cost")
        public double leapAuraCost = 200.0;
        @Comment("Tail Leap: Cooldown in seconds")
        public int leapCooldown = 6;
        @Comment("Tail Leap: Distance")
        public double leapDistance = 15.0;
        @Comment("Tail Leap: Distance with mastery")
        public double leapDistanceMastered = 30.0;
        @Comment("Tail Leap: Damage to anything collided with")
        public double leapDamage = 15.0;
        @Comment("Tail Leap: Damage to anything collided with, with mastery")
        public double leapDamageMastered = 30.0;
        @Comment("Tail Leap: Knockback ")
        public double leapKnockback = 4.0;
        @Comment("Tail Leap: Knockback  with mastery")
        public double leapKnockbackMastered = 8.0;

        @Comment("Wrap: Aura cost")
        public double wrapAuraCost = 300.0;
        @Comment("Wrap: Cooldown in second")
        public int wrapCooldown = 5;
        @Comment("Wrap: Range")
        public double wrapRange = 3.0;

        public Tail() {
        }
    }

    public static class ZeroGravity extends ManasSubConfig {
        @Comment("Skill Mastery Points")
        public double masteryPoints = 2_500.0;

        @Comment("Zero Gravity: Aura cost")
        public double floatAuraCost = 150.0;
        @Comment("Zero Gravity: Cooldown in seconds")
        public int floatCooldown = 1;
        @Comment("Zero Gravity: Most targets/blocks floating at once")
        public int maxFloats = 3;
        @Comment("Zero Gravity: Most targets/blocks floating at once with mastery")
        public int maxFloatsMastered = 6;
        @Comment("Zero Gravity: Seconds until anything floating is released")
        public int floatSeconds = 45;
        @Comment("Zero Gravity: Speed per tick a floating block gains per point of damage it takes")
        public double punchSpeed = 0.05;
        @Comment("Zero Gravity: Fastest a hit floating block can move  per tick")
        public double maxPunchSpeed = 4.0;
        @Comment("Zero Gravity: % of a floating block's speed kept each tick")
        public double blockDrag = 0.95;
        @Comment("Zero Gravity: Rising speed per tick")
        public double raiseSpeed = 0.2;
        @Comment("Zero Gravity: Speed a floating player gains each tick moving in a direction %")
        public double floatAcceleration = 0.03;
        @Comment("Zero Gravity: % of a floating player's speed lost to drag each tick")
        public double floatDragPercent = 0.025;
        @Comment("Zero Gravity: Most speed per tick drag can take away")
        public double floatDragLimit = 0.05;
        @Comment("Zero Gravity: Speed a floating player gains each tick while using wind manipulation or domination")
        public double windThrust = 0.1;
        @Comment("Zero Gravity: Fastest wind manipulation or domination can push a floating player per tick")
        public double windMaxSpeed = 1.5;
        @Comment("Zero Gravity: Fastest a floating player can move per tick")
        public double maxPlayerSpeed = 3.0;

        @Comment("Gravity Boost: Gravity boost added")
        public double gravityBoost = 1.0;

        @Comment("Self Gravity: Aura cost")
        public double selfAuraCost = 500.0;
        @Comment("Self Gravity: Cooldown in seconds")
        public int selfCooldown = 0;

        @Comment("Meteor Shower: Aura cost")
        public double showerAuraCost = 1_000.0;
        @Comment("Meteor Shower: Cooldown in seconds")
        public int showerCooldown = 30;
        @Comment("Meteor Shower: Blocks affected")
        public int showerBlocks = 10;
        @Comment("Meteor Shower: Blocks affected with mastery")
        public int showerBlocksMastered = 20;
        @Comment("Meteor Shower: Radius the blocks are taken from")
        public double showerSize = 15.0;
        @Comment("Meteor Shower: Area blocks are taken from with mastery")
        public double showerSizeMastered = 30.0;
        @Comment("Meteor Shower: Height the blocks form above the user")
        public double showerHeight = 200.0;
        @Comment("Meteor Shower: Speed the blocks ascend per second")
        public double showerSpeed = 20.0;
        @Comment("Meteor Shower: Speed the blocks ascend per second with mastery")
        public double showerSpeedMastered = 40.0;
        @Comment("Meteor Shower: Seconds before the blocks automatically falls")
        public int showerHoldSeconds = 15;
        @Comment("Meteor Shower: Damage multiplier on block hardness")
        public double showerHardness = 2.0;
        @Comment("Meteor Shower: Damage multiplier on block hardness with mastery")
        public double showerHardnessMastered = 3.0;
        @Comment("Meteor Shower: Multiplier on the damage")
        public double showerDamageScale = 1.25;

        @Comment("Devastation: Aura cost")
        public double devastationAuraCost = 5_000.0;
        @Comment("Devastation: Cooldown in seconds")
        public int devastationCooldown = 120;
        @Comment("Devastation: Blocks gathered into the meteor")
        public int devastationBlocks = 100;
        @Comment("Devastation: Blocks gathered into the meteor with mastery")
        public int devastationBlocksMastered = 200;
        @Comment("Devastation: radius the blocks are gathered from with mastery")
        public double devastationSize = 20.0;
        @Comment("Devastation: radius the blocks are gathered from with mastery")
        public double devastationSizeMastered = 40.0;
        @Comment("Devastation: Height the meteor forms above the user")
        public double devastationHeight = 200.0;
        @Comment("Devastation: Seconds before the meteor automatically falls")
        public int devastationHoldSeconds = 15;
        @Comment("Devastation: Damage multiplier on block hardness")
        public double devastationHardness = 3.0;
        @Comment("Devastation: Damage multiplier")
        public double devastationDamageScale = 1.25;
        @Comment("Devastation: Crater radius as a multiple of the meteor's radius")
        public double devastationCraterScale = 1.5;
        @Comment("Devastation: Radius of shockwave")
        public double devastationShockwaveRadius = 25.0;
        @Comment("Devastation: % of the meteor's damage the shockwave deals")
        public double devastationShockwaveDamage = 0.25;
        @Comment("Devastation: Wether the meteor breaks blocks")
        public boolean devastationBreaksBlocks = true;

        public ZeroGravity() {
        }
    }

    public static class BodyBulk extends ManasSubConfig {
        @Comment("Skill Mastery Points")
        public double masteryPoints = 2_500.0;

        @Comment("Body Bulk: Aura cost per 1 size grown, taken a little each tick while growing")
        public double auraCostPerSize = 1200.0;
        @Comment("Body Bulk: Cooldown in seconds")
        public int cooldown = 0;
        @Comment("Body Bulk: Size gained each tick")
        public double growthPerTick = 0.02;
        @Comment("Body Bulk: Max size the user can grow")
        public double maxSize = 1.5;
        @Comment("Body Bulk: Max size the user can gain grow with mastery")
        public double maxSizeMastered = 2.5;
        @Comment("Body Bulk: Damage per size gained")
        public double damagePerSize = 100.0;
        @Comment("Body Bulk: Armor per size gained")
        public double armorPerSize = 15.0;
        @Comment("Body Bulk: % of max health added per size gained")
        public double healthPercentPerSize = 0.1;
        @Comment("Body Bulk: Reach per size")
        public double reachPerSize = 1.0;

        @Comment("Stress Overload: % of max health the user has to be at or under")
        public double stressHealth = 0.5;
        @Comment("Stress Overload: Most Body Bulk damage multiplier")
        public double stressMaxMultiplier = 2.0;
        @Comment("Stress Overload: Seconds for the Body Bulk damage to double")
        public double stressDoubleSeconds = 25.0;

        @Comment("Slam: Aura cost")
        public double slamAuraCost = 300.0;
        @Comment("Slam: Cooldown in seconds")
        public int slamCooldown = 8;
        @Comment("Slam: Radius of the slam, grows with size")
        public double slamRadius = 2.0;
        @Comment("Slam: Radius of the shockwave, grows with size")
        public double slamShockwaveRadius = 6.0;
        @Comment("Slam: Melee damage multiplier for targets hit by the slam")
        public double slamDamage = 1.25;
        @Comment("Slam: Melee damage multiplier for targets hit by the shockwave")
        public double slamShockwaveDamage = 0.75;

        public BodyBulk() {
        }
    }

    public static class Bruiser extends ManasSubConfig {
        @Comment("Skill Mastery Points")
        public double masteryPoints = 2_500.0;

        @Comment("Power Up: Aura cost")
        public double powerUpAuraCost = 200.0;
        @Comment("Power Up: Size of a powered up body part")
        public double partScale = 1.5;

        @Comment("Power Up: Right arm damage added")
        public double rightArmDamage = 750.0;
        @Comment("Power Up: Right arm damage added with mastery")
        public double rightArmDamageMastered = 150.0;


        @Comment("Power Up: Right leg knockback resistance added")
        public double rightLegKnockbackResistance = 0.5;
        @Comment("Power Up: Right leg knockback resistance added with mastery")
        public double rightLegKnockbackResistanceMastered = 1.0;

        @Comment("Power Up: Left leg movement speed bonus %")
        public double leftLegSpeed = 0.2;
        @Comment("Power Up: Left leg movement speed bonus % with mastery")
        public double leftLegSpeedMastered = 0.4;
        @Comment("Power Up: Left leg jump boost added")
        public double leftLegJump = 0.2;

        @Comment("Power Move: Aura cost")
        public double powerMoveAuraCost = 800.0;

        @Comment("Right Arm: Cooldown in seconds")
        public int punchCooldown = 3;
        @Comment("Right Arm: Reach")
        public double punchRange = 4.0;
        @Comment("Right Arm: Damage")
        public double punchDamage = 50.0;
        @Comment("Right Arm: Damage with mastery")
        public double punchDamageMastered = 100.0;
        @Comment("Right Arm: % of physical damage added")
        public double punchDamagePercent = 1.0;
        @Comment("Right Arm: % of physical damage added with mastery")
        public double punchDamagePercentMastered = 1.5;
        @Comment("Right Arm: Radius of the shockwave")
        public double punchShockwaveRadius = 12.0;
        @Comment("Right Arm: % of the damage the shockwave deals")
        public double punchShockwaveDamage = 0.5;

        @Comment("Left Arm: Arm durability as a % of max HP")
        public double blockDurability = 1.0 / 3.0;
        @Comment("Left Arm: % of durability recovered per second while resting")
        public double blockRegen = 0.05;
        @Comment("Left Arm: Cooldown in seconds after the arm breaks")
        public int blockBrokenCooldown = 10;

        @Comment("Left Arm: Cooldown in seconds")
        public int swipeCooldown = 3;
        @Comment("Left Arm: Reach of the swipe")
        public double swipeRange = 4.0;
        @Comment("Left Arm: Radius the shockwave pushes mobs away")
        public double swipeShockwaveRadius = 10.0;
        @Comment("Left Arm: Damage")
        public double swipeDamage = 75.0;
        @Comment("Left Arm: Damage with mastery")
        public double swipeDamageMastered = 150.0;
        @Comment("Left Arm: % of physical damage added")
        public double swipeDamagePercent = 1.0;
        @Comment("Left Arm: % of physical damage added with mastery")
        public double swipeDamagePercentMastered = 1.5;
        @Comment("Left Arm: Knockback strength")
        public double swipeKnockback = 2.0;

        @Comment("Right Leg Stomp: Cooldown in seconds")
        public int stompCooldown = 5;
        @Comment("Right Leg: Width of the stomp9")
        public double stompSize = 5.0;
        @Comment("Right Leg: Width of the shockwave")
        public double stompShockwaveSize = 20.0;
        @Comment("Right Leg: Damage")
        public double stompDamage = 50.0;
        @Comment("Right Leg: Damage with mastery")
        public double stompDamageMastered = 100.0;
        @Comment("Right Leg: % of physical damage added")
        public double stompDamagePercent = 1.0;
        @Comment("Right Leg: % of physical damage added with mastery")
        public double stompDamagePercentMastered = 1.5;
        @Comment("Right Leg: % of the stomp's damage the shockwave deals")
        public double stompShockwaveDamage = 0.5;

        @Comment("Left Leg: Cooldown in seconds")
        public int leapCooldown = 10;
        @Comment("Left Leg: Launch speed per tick")
        public double leapSpeed = 5.0;
        @Comment("Left Leg: Launch speed per tick with mastery")
        public double leapSpeedMastered = 8.0;
        @Comment("Left Leg: Up tilt added to leap")
        public double leapLift = 0.1;
        @Comment("Left Leg: Radius of the shockwave, grows with the user's size")
        public double leapShockwaveRadius = 4.0;
        @Comment("Left Leg: Landing shockwave damage, dealt as this * size / 2")
        public double leapShockwaveDamage = 100.0;

        @Comment("Shoulder Check: Aura cost")
        public double shoulderCheckAuraCost = 400.0;
        @Comment("Shoulder Check: Cooldown in seconds")
        public int shoulderCheckCooldown = 6;
        @Comment("Shoulder Check: % of melee damage dealt to everything you go through")
        public double shoulderCheckDamagePercent = 1.15;
        @Comment("Shoulder Check: Blocks travelled")
        public double shoulderCheckDistance = 12.0;
        @Comment("Shoulder Check: Speed")
        public double shoulderCheckSpeed = 32.0;

        public Bruiser() {
        }
    }

    public static class Endurance extends ManasSubConfig {
        @Comment("Skill Mastery Points")
        public double masteryPoints = 2_500.0;

        @Comment("Enhance: Max size")
        public double maxSize = 3.0;
        @Comment("Enhance: Max size with mastery")
        public double maxSizeMastered = 4.5;
        @Comment("Enhance: Damage gained per size")
        public double damagePerSize = 5.5;
        @Comment("Enhance: Armor gained per size")
        public double armorPerSize = 40.0;
        @Comment("Enhance: % of movement speed lost per size gained")
        public double speedLostPerSize = 0.2;
        @Comment("Enhance: Reach per size")
        public double reachPerSize = 2.0;
        @Comment("Enhance: Size gained each tick")
        public double growthPerTick = 0.02;
        @Comment("Enhance: Cooldown in seconds")
        public int cooldown = 0;

        @Comment("Toughen Up: % of damage taken away for each 1% of health missing")
        public double toughenDamageReduction = 0.005;

        @Comment("Charge: Aura cost")
        public double chargeAuraCost = 300.0;
        @Comment("Charge: Cooldown in seconds")
        public int chargeCooldown = 8;
        @Comment("Charge: Seconds the charge can be held")
        public double chargeHoldSeconds = 6.0;
        @Comment("Charge: Seconds the charge can be held with mastery")
        public double chargeHoldSecondsMastered = 8.0;
        @Comment("Charge: Speed in blocks per second")
        public double chargeSpeed = 22.0;
        @Comment("Charge: Damage dealt for each point of armor")
        public double chargeDamagePerArmor = 1.0;
        @Comment("Charge: % of the charge damage blown away blocks deal")
        public double chargeDebrisDamage = 0.5;

        public Endurance() {
        }
    }

    public static class Jet extends ManasSubConfig {
        @Comment("Skill Mastery Points")
        public double masteryPoints = 2_500.0;

        @Comment("Boost: Extra % damage for each block per second the user moves at while propelled by jet")
        public double boostDamagePerSpeed = 0.01;
        @Comment("Wind Boost: Wind boost added while toggled on")
        public double windBoost = 1.0;

        @Comment("Slow Fall: Seconds the user can slow activate slow fall")
        public double slowFallSeconds = 3.0;
        @Comment("Slow Fall: Falling speed while slowed")
        public double slowFallSpeed = 2.0;

        @Comment("Jet Boost: Aura cost")
        public double boostAuraCost = 100.0;
        @Comment("Jet Boost: Cooldown in seconds")
        public int boostCooldown = 3;
        @Comment("Jet Boost: Uses before it goes on cooldown")
        public int boostCharges = 4;
        @Comment("Jet Boost: Boost distance")
        public double boostDistance = 15.0;
        @Comment("Jet Boost: Boost distance with mastery")
        public double boostDistanceMastered = 25.0;
        @Comment("Jet Boost: Up tilt added to the boost")
        public double boostLift = 0.2;
        @Comment("Jet Boost: Damage to anything the caster crashes into")
        public double boostDamage = 25.0;
        @Comment("Jet Boost: Damage with mastery")
        public double boostDamageMastered = 50.0;
        @Comment("Jet Boost: % of physical damage added")
        public double boostDamagePercent = 0.5;
        @Comment("Jet Boost: Speed gained each time the user boosts off a wall or ceiling")
        public double chainSpeed = 4.5;
        @Comment("Jet Boost: Speed gained each time with mastery")
        public double chainSpeedMastered = 5.0;
        @Comment("Jet Boost: Seconds without boosting before the built up speed is lost")
        public int chainSeconds = 10;
        @Comment("Jet Boost: Fastest a boost can go")
        public double maxBoostSpeed = 90.0;
        @Comment("Jet Boost: Speed the user pushes off a wall or ceiling with")
        public double pushOffSpeed = 12.0;

        @Comment("Jet Kick: Aura cost")
        public double kickAuraCost = 300.0;
        @Comment("Jet Kick: Cooldown in seconds")
        public int kickCooldown = 6;
        @Comment("Jet Kick: Range the user can rush a target from")
        public double kickRange = 24.0;
        @Comment("Jet Kick: Speed the user rushes at")
        public double rushSpeed = 35.0;
        @Comment("Jet Kick: Damage")
        public double kickDamage = 50.0;
        @Comment("Jet Kick: Damage with mastery")
        public double kickDamageMastered = 100.0;
        @Comment("Jet Kick: % of physical damage added")
        public double kickDamagePercent = 1.0;
        @Comment("Jet Kick: % of physical damage added with mastery")
        public double kickDamagePercentMastered = 1.5;
        @Comment("Jet Kick: Blocks the target is knocked back")
        public double kickKnockback = 15.0;
        @Comment("Jet Kick: Radius of the shockwave")
        public double kickShockwaveRadius = 4.0;

        @Comment("Jet Push: Aura cost")
        public double pushAuraCost = 500.0;
        @Comment("Jet Push: Cooldown in seconds")
        public int pushCooldown = 15;
        @Comment("Jet Push: Seconds it lasts")
        public int pushSeconds = 7;
        @Comment("Jet Push: Range")
        public double pushRange = 3.0;
        @Comment("Jet Push: How much larger than the user a target can be")
        public double pushMaxSize = 1.5;
        @Comment("Jet Push: Speed")
        public double pushSpeed = 25.0;
        @Comment("Jet Push: Damage when the target is pushed through blocks")
        public double pushDamage = 100.0;
        @Comment("Jet Push: Damage with mastery")
        public double pushDamageMastered = 200.0;
        @Comment("Jet Push: Damage added per point of hardness of the blocks broken")
        public double pushHardnessDamage = 2.0;
        @Comment("Jet Push: Hardest block that can be broken through")
        public double pushMaxHardness = 20.0;

        @Comment("Jet Counter: Aura cost")
        public double counterAuraCost = 300.0;
        @Comment("Jet Counter: Cooldown in seconds")
        public int counterCooldown = 10;
        @Comment("Jet Counter: Seconds the counter window lasts")
        public double counterSeconds = 1.5;
        @Comment("Jet Counter: Seconds the counter window lasts with mastery")
        public double counterSecondsMastered = 3.0;
        @Comment("Jet Counter: Damage")
        public double counterDamage = 100.0;
        @Comment("Jet Counter: Damage with mastery")
        public double counterDamageMastered = 200.0;
        @Comment("Jet Counter: % of physical damage added")
        public double counterDamagePercent = 1.0;
        @Comment("Jet Counter: Seconds the target is stunned")
        public int counterStunSeconds = 3;
        @Comment("Jet Counter: Blocks the user rises before dropping")
        public double counterHeight = 6.0;

        @Comment("Jet Dodge: Aura cost")
        public double dodgeAuraCost = 50.0;
        @Comment("Jet Dodge: Cooldown in seconds")
        public int dodgeCooldown = 1;
        @Comment("Jet Dodge: Distance")
        public double dodgeDistance = 5.0;
        @Comment("Jet Dodge: Distance with mastery")
        public double dodgeDistanceMastered = 10.0;
        @Comment("Jet Dodge: Speed ")
        public double dodgeSpeed = 35.0;
        @Comment("Jet Dodge: Speed the user bounces off a wall they dodge into")
        public double dodgeBounceSpeed = 12.0;
        @Comment("Jet Dodge: Upward speed of that bounce")
        public double dodgeBounceUp = 10.0;

        public Jet() {
        }
    }

    public static class Gigantification extends ManasSubConfig {
        @Comment("Skill Mastery Points")
        public double masteryPoints = 2_500.0;

        @Comment("Grow: Aura cost per block of height grown")
        public double growAuraCost = 60.0;
        @Comment("Grow: Blocks of height gained each tick")
        public double growthPerTick = 0.05;
        @Comment("Grow: Blocks of height gained each tick with mastery")
        public double growthPerTickMastered = 0.10;
        @Comment("Grow: Biggest size the user can grow to")
        public double maxSize = 4.5;
        @Comment("Grow: Biggest size the user can grow to with mastery")
        public double maxSizeMastered = 6.5;
        @Comment("Grow: Armor gained per size gained")
        public double armorPerSize = 7.0;
        @Comment("Grow: Damage gained per size gained")
        public double damagePerSize = 7.0;
        @Comment("Grow: % of movement speed lost per size gained")
        public double speedLostPerSize = 0.075;
        @Comment("Grow: Reach per size of height")
        public double reachPerSize = 1.0;
        @Comment("Kick, Grab, Swat and Crush: Size the user has to gain before they can be used")
        public double minSize = 1.0;

        @Comment("Kick: Aura cost")
        public double kickAuraCost = 2000.0;
        @Comment("Kick: Cooldown in seconds")
        public int kickCooldown = 10;
        @Comment("Kick: Ticks the kick takes to land")
        public int kickWindup = 8;
        @Comment("Kick: Ticks added per size gained")
        public int kickWindupPerSize = 6;
        @Comment("Kick: Damage per size gained")
        public double kickSizeDamage = 7.0;
        @Comment("Kick: Damage per size gained with mastery")
        public double kickSizeDamageMastered = 6.0;
        @Comment("Kick: % of physical damage added")
        public double kickDamagePercent = 1.0;
        @Comment("Kick: % of physical damage added with mastery")
        public double kickDamagePercentMastered = 1.1;
        @Comment("Kick: Blocks a kicked target is knocked back")
        public double kickKnockback = 10.0;
        @Comment("Kick: Blocks of knockback added per size gained")
        public double kickKnockbackPerSize = 6.0;
        @Comment("Kick: Blocks kicked up at normal size")
        public int kickBlocks = 8;
        @Comment("Kick: Blocks kicked up per size gained")
        public double kickBlocksPerSize = 12.0;
        @Comment("Kick: Width of the wall the kick breaks through at normal size")
        public double kickWallWidth = 3.0;
        @Comment("Kick: Height of the wall the kick breaks through at normal size")
        public double kickWallHeight = 2.0;
        @Comment("Kick: Depth of the wall the kick breaks through at normal size")
        public double kickWallDepth = 2.0;
        @Comment("Kick: Blocks added to the wall's width and height per size gained")
        public double kickWallPerSize = 2.0;
        @Comment("Kick: Most blocks one kick can break out of a wall")
        public int kickWallMaxBlocks = 128;
        @Comment("Kick: Hardest block the kick can break or kick up")
        public double kickMaxHardness = 20.0;
        @Comment("Kick: Speed of kicked blocks")
        public double kickBlockSpeed = 30.0;
        @Comment("Kick: Damage per block a kicked block hits with")
        public double kickSpeedDamage = 2.0;
        @Comment("Kick: Damage per block with mastery")
        public double kickSpeedDamageMastered = 3.0;
        @Comment("Kick: Damage per point of hardness of a kicked block")
        public double kickHardnessDamage = 2.0;

        @Comment("Stomp: Aura cost")
        public double stompAuraCost = 600.0;
        @Comment("Stomp: Cooldown in seconds")
        public int stompCooldown = 5;
        @Comment("Stomp: Width at normal size")
        public double stompSize = 5.0;
        @Comment("Stomp: Width added per size gained")
        public double stompSizePerSize = 2.0;
        @Comment("Stomp: Damage per size gained")
        public double stompDamage = 15.0;
        @Comment("Stomp: Damage per size gained with mastery")
        public double stompDamageMastered = 20.0;
        @Comment("Stomp: % of physical damage added")
        public double stompDamagePercent = 0.5;
        @Comment("Stomp: Width of the shockwave multiplied by the stomp's")
        public double stompShockwaveScale = 2.0;
        @Comment("Stomp: % of the stomp's damage the shockwave deals")
        public double stompShockwaveDamage = 0.5;
        @Comment("Stomp: Blocks shot up at normal size")
        public int stompBlocks = 6;
        @Comment("Stomp: Blocks shot up per size gained")
        public double stompBlocksPerSize = 3.0;
        @Comment("Stomp: Damage per point of hardness of a block that hits something")
        public double stompHardnessDamage = 2.0;

        @Comment("Grab: Aura cost")
        public double grabAuraCost = 500.0;
        @Comment("Grab: Cooldown in seconds")
        public int grabCooldown = 6;
        @Comment("Grab: Blocks a thrown target flies at normal size")
        public double throwDistance = 24.0;
        @Comment("Grab: Blocks added to the throw per size gained")
        public double throwDistancePerSize = 12.0;
        @Comment("Grab: Blocks added to the throw per point of physical damage")
        public double throwDistancePercent = 0.3;
        @Comment("Grab: Farthest a target can be thrown")
        public double throwMaxDistance = 1000.0;
        @Comment("Grab: Damage when a target lands or hits a wall")
        public double throwImpactDamage = 50.0;
        @Comment("Grab: Blocks in the boulder at normal size")
        public int rockBlocks = 4;
        @Comment("Grab: Blocks added to the boulder per size gained")
        public double rockBlocksPerSize = 6.0;
        @Comment("Grab: Boulder damage")
        public double rockDamage = 200.0;
        @Comment("Grab: Boulder damage per point of hardness of its blocks")
        public double rockHardnessDamage = 2.0;
        @Comment("Grab: Range the boulder is thrown at")
        public double rockThrowRange = 48.0;
        @Comment("Grab: Boulder speed per tick")
        public double rockThrowSpeed = 2.0;

        @Comment("Swat: Aura cost")
        public double swatAuraCost = 1000.0;
        @Comment("Swat: Cooldown in seconds")
        public int swatCooldown = 12;
        @Comment("Swat: Blocks the target is knocked away")
        public double swatKnockback = 50.0;
        @Comment("Swat: Blocks the target is knocked away with mastery")
        public double swatKnockbackMastered = 100.0;
        @Comment("Swat: % of physical damage dealt, multiplied by size gained / swatSizeDivisor")
        public double swatDamagePercent = 1.0;
        @Comment("Swat: Size gained is divided by this for the damage")
        public double swatSizeDivisor = 2.5;

        @Comment("Crush: Aura cost")
        public double crushAuraCost = 1000.0;
        @Comment("Crush: Cooldown in seconds")
        public int crushCooldown = 12;
        @Comment("Crush: Seconds it can be held for")
        public int crushSeconds = 3;
        @Comment("Crush: Seconds it can be held for with mastery")
        public int crushSecondsMastered = 5;
        @Comment("Crush: % of physical damage dealt every second, multiplied by size gained / crushSizeDivisor")
        public double crushDamagePercent = 1.0;
        @Comment("Crush: Size gained is divided by this for the damage")
        public double crushSizeDivisor = 2.5;

        public Gigantification() {
        }
    }

    public static class TransformingArms extends ManasSubConfig {
        @Comment("Skill Mastery Points")
        public double masteryPoints = 2_500.0;

        @Comment("Transform: Aura cost")
        public double transformAuraCost = 100.0;
        @Comment("Transform: Cooldown in seconds")
        public int transformCooldown = 0;

        @Comment("Claws: Damage added")
        public double clawDamage = 25.0;
        @Comment("Claws: Damage added with mastery")
        public double clawDamageMastered = 50.0;

        @Comment("Axe: Damage added")
        public double axeDamage = 50.0;
        @Comment("Axe: Damage added with mastery")
        public double axeDamageMastered = 100.0;
        @Comment("Axe: Attacks per second")
        public double axeAttackSpeed = 1.0;
        @Comment("Axe: Axe breaking speed")
        public double axeBreakSpeed = 8.0;

        @Comment("Spear: Damage added")
        public double spearDamage = 35.0;
        @Comment("Spear: Damage added with mastery")
        public double spearDamageMastered = 70.0;
        @Comment("Spear: Attack range added")
        public double spearReach = 5.0;

        @Comment("Axe and Spear: % of a melee hit dealt to everything around the target")
        public double sweepDamage = 0.5;

        public TransformingArms() {
        }
    }

    public static class Landmine extends ManasSubConfig {
        @Comment("Skill Mastery Points")
        public double masteryPoints = 2_500.0;
        @Comment("Landmine, Detonation and Remote Detonation explosions break blocks")
        public boolean explosionsBreakBlocks = true;

        @Comment("Projectile Bombs: Width of the explosion a projectile makes")
        public double projectileSize = 1.0;
        @Comment("Projectile Bombs: Width of the explosion with mastery")
        public double projectileSizeMastered = 2.0;
        @Comment("Projectile Bombs: Explosion damage")
        public double projectileDamage = 25.0;
        @Comment("Projectile Bombs: Explosion damage with mastery")
        public double projectileDamageMastered = 50.0;

        @Comment("Landmine: Aura cost")
        public double mineAuraCost = 100.0;
        @Comment("Landmine: Cooldown in seconds")
        public int mineCooldown = 2;
        @Comment("Landmine: Range to place a landmine on the block being looked at")
        public double mineRange = 5.0;
        @Comment("Landmine: Most landmines a user can have placed")
        public int maxMines = 10;
        @Comment("Landmine: Width of the explosion")
        public double mineSize = 3.0;
        @Comment("Landmine: Width of the explosion with mastery")
        public double mineSizeMastered = 6.0;
        @Comment("Landmine: Explosion damage")
        public double mineDamage = 150.0;
        @Comment("Landmine: Explosion damage with mastery")
        public double mineDamageMastered = 300.0;

        @Comment("Detonation: Aura cost")
        public double bombAuraCost = 200.0;
        @Comment("Detonation: Cooldown in seconds")
        public int bombCooldown = 2;
        @Comment("Detonation and Remote Detonation: Range to place a bomb on a target")
        public double bombRange = 5.0;
        @Comment("Detonation: Most bombs one user can place")
        public int maxBombs = 5;
        @Comment("Detonation: Most bombs with mastery")
        public int maxBombsMastered = 10;
        @Comment("Detonation: Width of the explosion when the target dies")
        public double bombSize = 10.0;
        @Comment("Detonation: Width of the explosion with mastery")
        public double bombSizeMastered = 15.0;
        @Comment("Detonation: Explosion damage")
        public double bombDamage = 200.0;
        @Comment("Detonation: Explosion damage with mastery")
        public double bombDamageMastered = 400.0;
        @Comment("Detonation: % of the target's max health added to the damage")
        public double bombHealthPercent = 0.15;
        @Comment("Detonation: % of the target's max health added with mastery")
        public double bombHealthPercentMastered = 0.3;

        @Comment("Remote Detonation: Aura cost")
        public double remoteAuraCost = 200.0;
        @Comment("Remote Detonation: Cooldown in seconds")
        public int remoteCooldown = 2;
        @Comment("Remote Detonation: Most remote bombs a user can have placed")
        public int maxRemoteBombs = 5;
        @Comment("Remote Detonation: Width of the explosion")
        public double remoteSize = 4.0;
        @Comment("Remote Detonation: Width of the explosion with mastery")
        public double remoteSizeMastered = 8.0;
        @Comment("Remote Detonation: Explosion damage")
        public double remoteDamage = 250.0;
        @Comment("Remote Detonation: Explosion damage with mastery")
        public double remoteDamageMastered = 500.0;

        public Landmine() {
        }
    }

    public static class Electrification extends ManasSubConfig {
        public double auraCostPercent = 0.03;
        public int wattageLimit = 10;
        public int wattageLimitMastered = 15;
        public int wattageSeconds = 60;
        public int dischargeTicks = 40;
        public double dischargeRadius = 7.5;
        public double dischargeRadiusMastered = 10.0;
        public double dischargeAuraDivisor = 2_500.0;
        public double dischargeCap = 40.0;
        public double dischargeCapMastered = 60.0;
        public int maxPointers = 3;
        public int maxPointersMastered = 5;
        public int pointerSeconds = 30;
        public double pointerAuraDivisor = 375.0;
        public double pointerCap = 30.0;
        public double pointerCapMastered = 40.0;
        public int pointerParalysisTicks = 40;
        public double conductionRange = 4.0;
        public double conductionRangeMastered = 6.0;
        public double conductionDamage = 0.5;
        public double shortCircuitRadius = 12.0;
        public double shortCircuitRadiusMastered = 16.0;
        public double shortCircuitMultiplier = 3.0;
        public int dazeSeconds = 15;
        public int dazeSecondsMastered = 10;

        public Electrification() {
        }
    }

    public static class SlideAndGlide extends ManasSubConfig {
        @Comment("Skill Mastery Points")
        public double masteryPoints = 3_000.0;
        @Comment("Magicule cost to acquire")
        public double acquiringCost = 75_000.0;

        @Comment("Mastery % (0-1) where Slide and Glide becomes a toggle and can glide on walls and ceilings")
        public double toggleUnlockMastery = 0.2;
        @Comment("Mastery % (0-1) where Scrappy Thrust Style no longer needs the user on a wall or ceiling")
        public double freeThrustMastery = 0.35;
        @Comment("Mastery % (0-1) where Slap Style unlocks")
        public double slapUnlockMastery = 0.5;
        @Comment("Mastery % (0-1) where Extra Oomph unlocks")
        public double oomphUnlockMastery = 0.6;

        @Comment("Slide and Glide: Movement speed bonus at 0% mastery (0.25 = +25%)")
        public double minSlideSpeed = 0.25;
        @Comment("Slide and Glide: Movement speed bonus at 100% mastery (Gearshift Overdrive is +50%)")
        public double maxSlideSpeed = 0.5;
        @Comment("Slide and Glide: Extra step height while sliding")
        public double slideStepBonus = 0.5;
        @Comment("Slide and Glide: Extra movement speed while gliding on all fours (makes up for not sprinting)")
        public double crawlSpeedBonus = 0.3;

        @Comment("Scrappy Thrust Style: Light damage")
        public double thrustDamage = 35.0;
        @Comment("Scrappy Thrust Style: Aura cost")
        public double thrustAuraCost = 100.0;
        @Comment("Scrappy Thrust Style: Cooldown in seconds")
        public int thrustCooldown = 1;
        @Comment("Scrappy Thrust Style: Blocks per tick the ball of light travels")
        public double thrustSpeed = 2.5;
        @Comment("Scrappy Thrust Style: Ticks before the ball of light fades")
        public int thrustLifetime = 30;

        @Comment("Slap Style: Cooldown in seconds after a successful repel")
        public int slapCooldown = 30;

        @Comment("Knuckle Style: Physical damage multiplier")
        public double knuckleDamageMultiplier = 3.0;
        @Comment("Knuckle Style: Extra light damage as a share of the original hit")
        public double knuckleLightShare = 0.5;
        @Comment("Knuckle Style: Explosion damage to the target as a share of the boosted hit")
        public double knuckleBlastShare = 0.25;
        @Comment("Knuckle Style: Explosion damage to the user as a share of the boosted hit")
        public double knuckleSelfBlastShare = 0.1;

        @Comment("Reflexes: Chance (0-1) to ignore damage while in Knuckle Style")
        public double reflexesChance = 0.25;

        @Comment("Extra Oomph: Health % (0-1) the user must fall below")
        public double oomphHealthThreshold = 0.4;
        @Comment("Extra Oomph: Ticks the user must stay below the threshold")
        public int oomphDelayTicks = 20;
        @Comment("Extra Oomph: Slide and Glide speed multiplier")
        public double oomphSpeedMultiplier = 2.0;
        @Comment("Extra Oomph: Dodge chance (0-1)")
        public double oomphDodgeChance = 0.5;
        @Comment("Extra Oomph: Quirk damage multiplier")
        public double oomphDamageMultiplier = 2.0;

        public SlideAndGlide() {
        }
    }

    public static class Rewind extends ManasSubConfig {
        @Comment("Skill Mastery Points")
        public double masteryPoints = 2_500.0;

        @Comment("Horn of Time: Ticks between each stocked second of rewind (1200 = 1 minute)")
        public int stockIntervalTicks = 1200;

        @Comment("Rewound: Ticks of history rewound per tick held (2 = rewinds at double speed). Stock is spent at the same rate")
        public int rewindSpeed = 2;
        @Comment("Rewound: Seconds of history kept for the user")
        public int ownerHistorySeconds = 180;
        @Comment("Rewound: Seconds of history kept for others near the user")
        public int otherHistorySeconds = 60;
        @Comment("Rewound: Range around the user where others have their history kept")
        public double trackRange = 16.0;
        @Comment("Rewound: Range to start rewinding someone else, and how far they can get before it stops")
        public double targetRange = 12.0;

        public Rewind() {
        }
    }

    public static class FierceWings extends ManasSubConfig {
        @Comment("Skill Mastery Points")
        public double masteryPoints = 2_500.0;

        @Comment("Wings: Feathers from 0% to 49% mastery")
        public int feathers = 100;
        @Comment("Wings: Feathers from 50% to 99% mastery")
        public int feathersHalfMastered = 150;
        @Comment("Wings: Feathers at 100% mastery")
        public int feathersMastered = 200;
        @Comment("Wings: Ticks for one feather to grow back (1200 = 1 minute)")
        public int regrowTicks = 1200;

        @Comment("Weakness to Flames: Feathers lost when hit by a flame attack")
        public int flameFeatherLoss = 5;
        @Comment("Weakness to Flames: Chance (0-1) to lose feathers")
        public double flameChance = 1.0;
        @Comment("Weakness to Flames: Chance (0-1) with Flame Attack Resistance")
        public double flameResistanceChance = 0.5;
        @Comment("Weakness to Flames: Chance (0-1) with Flame Attack Nullification")
        public double flameNullificationChance = 0.05;

        @Comment("Take Flight!: Flying needs more feathers than this")
        public int minFlightFeathers = 10;
        @Comment("Take Flight!: Boosting needs more feathers than this")
        public int minBoostFeathers = 25;
        @Comment("Take Flight!: Feathers spent per boost")
        public int boostFeatherCost = 3;
        @Comment("Take Flight!: Cruising speed in blocks per tick with no feathers, rising to the full-feather speed")
        public double minCruiseSpeed = 0.6;
        @Comment("Take Flight!: Cruising speed in blocks per tick at full feathers")
        public double maxCruiseSpeed = 1.6;
        @Comment("Take Flight!: Boost strength with no feathers, rising to the full-feather strength")
        public double minBoost = 0.6;
        @Comment("Take Flight!: Boost strength at full feathers")
        public double maxBoost = 1.6;

        @Comment("Feather Cannon: Feathers spent and fired")
        public int cannonFeathers = 20;
        @Comment("Feather Cannon: Physical damage per feather")
        public double cannonDamage = 25.0;
        @Comment("Feather Cannon: Damage per feather from 50% mastery")
        public double cannonDamageHalfMastered = 35.0;
        @Comment("Feather Cannon: Damage per feather at 100% mastery")
        public double cannonDamageMastered = 45.0;
        @Comment("Feather Cannon: Range to lock onto a target")
        public double cannonRange = 32.0;

        @Comment("Feather Blades: Feathers spent per blade")
        public int bladeFeatherCost = 1;
        @Comment("Feather Blades: Extra damage per point of attack speed above the blade's own")
        public double bladeAttackSpeedScaling = 0.5;

        @Comment("Feather Boost: Feathers spent")
        public int boostFeathers = 5;
        @Comment("Feather Boost: Ticks the boost lasts")
        public int boostTicks = 100;
        @Comment("Feather Boost: Attack speed bonus (0.5 = +50%)")
        public double boostAttackSpeed = 0.5;
        @Comment("Feather Boost: Movement speed bonus (0.3 = +30%)")
        public double boostMovementSpeed = 0.3;
        @Comment("Feather Boost: Range to boost an ally")
        public double boostRange = 12.0;

        public FierceWings() {
        }
    }

    public static class Spider extends ManasSubConfig {
        @Comment("Skill Mastery Points")
        public double masteryPoints = 2_500.0;
        @Comment("Magicule cost to acquire")
        public double acquiringCost = 80_000.0;

        @Comment("Spider Sense: Presence Sense added while toggled on")
        public double presenceSense = 3.0;
        @Comment("Spider Sense: Dodge chance gained per extra multiple of the attacker's EP (0.25 = 25% at double their EP)")
        public double dodgePerEpRatio = 0.25;
        @Comment("Spider Sense: Guaranteed dodge chance at 100% mastery")
        public double masteredDodge = 0.25;
        @Comment("Spider Sense: Highest dodge chance")
        public double maxDodge = 0.5;

        @Comment("Spider Power: Bonus to melee damage, movement speed, knockback resistance and armor")
        public double power = 0.2;
        @Comment("Spider Power: Bonus with Super Strength Enhancement 1, 2 and 3")
        public double powerLevel1 = 0.25;
        public double powerLevel2 = 0.35;
        public double powerLevel3 = 0.45;

        @Comment("Web Swing: How far a web can reach")
        public double swingRange = 48.0;

        @Comment("Web Shooters: Damage per shot")
        public double shooterDamage = 25.0;
        @Comment("Web Shooters: Shots before reloading, before Web Enhancement")
        public int shooterAmmo = 12;
        @Comment("Web Shooters: Extra shots per Web Enhancement level")
        public int ammoPerWebLevel = 2;
        @Comment("Web Shooters: Damage bonus per Web Enhancement level (0.2 = +20%)")
        public double damagePerWebLevel = 0.2;
        @Comment("Web Shooters and Electric Web: Reload time in seconds")
        public int reloadSeconds = 30;
        @Comment("Web Shooters: Range to lock onto a target")
        public double shotRange = 32.0;

        @Comment("Impact Web: Damage")
        public double impactDamage = 75.0;
        @Comment("Impact Web: Cooldown in seconds")
        public int impactCooldown = 3;

        @Comment("Trip Web: How far the device can be shot")
        public double tripRange = 24.0;
        @Comment("Trip Web: Longest trip line")
        public double tripLength = 16.0;
        @Comment("Trip Web: Most devices one user can have out")
        public int maxTripDevices = 3;
        @Comment("Trip Web: Seconds before a device falls apart")
        public int tripLifetime = 300;

        @Comment("Electric Web: Shots before reloading")
        public int electricAmmo = 6;
        @Comment("Electric Web: Physical damage per shot")
        public double electricDamage = 25.0;
        @Comment("Electric Web: Extra electric damage per shot")
        public double electricExtraDamage = 25.0;
        @Comment("Electric Web: Paralysis length in ticks")
        public int electricParalysisTicks = 60;

        @Comment("Web Blossom: Damage per web")
        public double blossomDamage = 70.0;
        @Comment("Web Blossom: Radius of the webs")
        public double blossomRadius = 15.0;
        @Comment("Web Blossom: Cooldown in seconds")
        public int blossomCooldown = 20;

        @Comment("Iron Spider Arms: Damage per waldo strike, before Spider Power")
        public double waldoDamage = 30.0;
        @Comment("Iron Spider Arms: Reach of the waldos")
        public double waldoRange = 4.5;
        @Comment("Iron Spider Arms: Ticks between waldo strikes")
        public int waldoStrikeTicks = 10;
        @Comment("Iron Spider Arms: Jump strength bonus (0.3 = +30%)")
        public double waldoJumpBonus = 0.3;
        @Comment("Iron Spider Arms: Share (0-1) of fall damage the waldos absorb")
        public double waldoFallAbsorb = 0.5;

        @Comment("Webbed: Web hits needed before a target is Webbed")
        public int hitsToWeb = 3;
        @Comment("Webbed: Seconds web hits are remembered")
        public int webMemorySeconds = 10;
        @Comment("Webbed: Ticks the effect lasts")
        public int webbedTicks = 100;

        @Comment("Spidey Smarts: Chance (0-1) for a Combat Token per hostile mob killed")
        public double combatTokenChance = 0.1;
        @Comment("Spidey Smarts: Chance (0-1) for a Raid Token per raid won")
        public double raidTokenChance = 0.4;
        @Comment("Spidey Smarts: Chance (0-1) for a Research Token per skill, quirk, battlewill or magic learned or mastered")
        public double researchTokenChance = 0.2;

        public Spider() {
        }
    }

    public static class Grabbing extends ManasSubConfig {
        @Comment("Seconds a grab can hold a mob that's hostile")
        public int hostileHoldSeconds = 7;

        public Grabbing() {
        }
    }

    public static class Weld extends ManasSubConfig {
        @Comment("Skill Mastery Points")
        public double masteryPoints = 2_500.0;
        @Comment("Weld, Arrest, Weldcraft, Attach and Transport: Range")
        public double targetRange = 8.0;

        @Comment("Weld: Aura cost")
        public double weldAuraCost = 200.0;
        @Comment("Weld: Cooldown in seconds")
        public int weldCooldown = 10;
        @Comment("Weld: Seconds the target is anchored to the ground")
        public int weldSeconds = 15;

        @Comment("Arrest: Aura cost")
        public double arrestAuraCost = 200.0;
        @Comment("Arrest: Cooldown in seconds")
        public int arrestCooldown = 10;
        @Comment("Arrest: Seconds the target can't use active abilities")
        public int arrestSeconds = 15;

        @Comment("Weldcraft: Aura cost")
        public double weldcraftAuraCost = 400.0;
        @Comment("Weldcraft: Cooldown in seconds")
        public int weldcraftCooldown = 20;
        @Comment("Weldcraft: Seconds the target can't move, fly, see or activate skills")
        public int weldcraftSeconds = 15;

        @Comment("Attach: Aura cost")
        public double attachAuraCost = 100.0;
        @Comment("Attach: Cooldown in seconds")
        public int attachCooldown = 3;

        @Comment("Transport: Aura cost")
        public double transportAuraCost = 100.0;
        @Comment("Transport: Cooldown in seconds")
        public int transportCooldown = 2;
        @Comment("Transport: Max targets welded onto the user at once")
        public int maxTransported = 3;

        public Weld() {
        }
    }

    public static class Whale extends ManasSubConfig {
        @Comment("Skill Mastery Points")
        public double masteryPoints = 2_500.0;

        @Comment("Click Sound: Aura cost")
        public double clickAuraCost = 300.0;
        @Comment("Click Sound: Cooldown in seconds")
        public int clickCooldown = 15;
        @Comment("Click Sound: Width of the area around the user")
        public double clickSize = 10.0;
        @Comment("Click Sound: Seconds the targets are paralyzed")
        public int clickStunSeconds = 3;

        @Comment("Whale Strike: Aura cost")
        public double strikeAuraCost = 200.0;
        @Comment("Whale Strike: Cooldown in seconds")
        public int strikeCooldown = 5;
        @Comment("Whale Strike: Reach of the headbutt")
        public double strikeRange = 5.0;
        @Comment("Whale Strike: Water damage")
        public double strikeDamage = 50.0;
        @Comment("Whale Strike: Water damage with mastery")
        public double strikeDamageMastered = 100.0;
        @Comment("Whale Strike: % of physical damage added")
        public double strikeDamagePercent = 1.0;
        @Comment("Whale Strike: Knockback strength")
        public double strikeKnockback = 1.5;

        public Whale() {
        }
    }

    public static class WholeBodyLens extends ManasSubConfig {
        @Comment("Skill Mastery Points")
        public double masteryPoints = 2_500.0;
        @Comment("Light Affinity: Light boost added")
        public double lightBoost = 1.0;

        @Comment("Light Charge Up: Charge gained every second under the sun")
        public double sunCharge = 5.0;
        @Comment("Light Charge Up: Charge gained every second under the sun with mastery")
        public double sunChargeMastered = 10.0;
        @Comment("Light Charge Up: Charge gained per point of light damage taken")
        public double lightDamageCharge = 0.2;
        @Comment("Light Charge Up: Most light that can be stored")
        public double maxCharge = 1_500.0;

        @Comment("Condensed Light: Aura cost")
        public double beamAuraCost = 200.0;
        @Comment("Condensed Light: Cooldown in seconds")
        public int beamCooldown = 5;
        @Comment("Condensed Light: Range ")
        public double beamRange = 40.0;
        @Comment("Condensed Light: Light damage per charge")
        public double beamDamagePerCharge = 1.0;

        @Comment("Flash Capture: Aura cost")
        public double flashAuraCost = 200.0;
        @Comment("Flash Capture: Cooldown in seconds")
        public int flashCooldown = 10;
        @Comment("Flash Capture: Radius enemies get blinded")
        public double flashRadius = 5.0;
        @Comment("Flash Capture: Radius enemies get blinded with mastery")
        public double flashRadiusMastered = 10.0;
        @Comment("Flash Capture: Seconds enemies stay blinded")
        public double flashSeconds = 6.0;

        @Comment("Lens Array: Aura cost")
        public double lensAuraCost = 300.0;
        @Comment("Lens Array: Cooldown in seconds")
        public int lensCooldown = 20;
        @Comment("Lens Array: Radius hidden enemies get revealed")
        public double lensRadius = 10.0;
        @Comment("Lens Array: Radius hidden enemies get revealed")
        public double lensRadiusMastered = 15.0;
        @Comment("Lens Array: Seconds they stay revealed")
        public double lensSeconds = 30.0;
        @Comment("Lens Array: Highest Presence Concealment it can see through")
        public int lensConcealment = 2;
        @Comment("Lens Array: Highest Presence Concealment it can see through with mastery")
        public int lensConcealmentMastered = 3;

        public WholeBodyLens() {
        }
    }

    public static class Wing extends ManasSubConfig {
        @Comment("Skill Mastery Points")
        public double masteryPoints = 2_500.0;
        @Comment("Air Affinity: Wind boost added")
        public double airBoost = 1.0;
        @Comment("Flight: Flight speed multiplier")
        public double flightSpeedMultiplier = 1.25;

        @Comment("Boost: Aura cost every second")
        public double boostAuraCost = 50.0;
        @Comment("Boost: Speed in blocks per second")
        public double boostSpeed = 50.0;
        @Comment("Boost: Speed multiplier with mastery")
        public double boostSpeedMasteredMultiplier = 1.35;

        @Comment("Sky Hunter: Damage added while in the air")
        public double skyHunterDamage = 10.0;
        @Comment("Sky Hunter: Damage added while in the air with mastery")
        public double skyHunterDamageMastered = 20.0;

        @Comment("Airborne: Aura cost")
        public double airborneAuraCost = 300.0;
        @Comment("Airborne: Cooldown in seconds")
        public int airborneCooldown = 8;
        @Comment("Airborne: Blocks the user flies up")
        public double airborneHeight = 50.0;
        @Comment("Airborne: Radius of the takeoff blast")
        public double airborneRadius = 5.0;
        @Comment("Airborne: Radius of the takeoff blast with mastery")
        public double airborneRadiusMastered = 10.0;
        @Comment("Airborne: Wind damage on takeoff")
        public double airborneDamage = 75.0;
        @Comment("Airborne: Wind damage with mastery")
        public double airborneDamageMastered = 150.0;

        @Comment("Dive: Aura cost")
        public double diveAuraCost = 200.0;
        @Comment("Dive: Cooldown in seconds")
        public int diveCooldown = 5;
        @Comment("Dive: Starting speed in blocks per second")
        public double diveSpeed = 60.0;
        @Comment("Dive: Speed added each time the dive speeds up")
        public double diveSpeedIncrease = 20.0;
        @Comment("Dive: Ticks between each speed up")
        public int diveSpeedTicks = 10;
        @Comment("Dive: Fastest the dive can get")
        public double diveMaxSpeed = 400.0;
        @Comment("Dive: Shockwave damage per size at the starting speed")
        public double diveDamage = 50.0;
        @Comment("Dive: Shockwave radius per size at the starting speed")
        public double diveRadius = 4.0;
        @Comment("Dive: Range to lock onto a target")
        public double diveTargetRange = 64.0;
        @Comment("Dive: Degrees a target can be locked onto")
        public double diveAimDegrees = 15.0;

        @Comment("Carry: Aura cost")
        public double carryAuraCost = 100.0;
        @Comment("Carry: Cooldown in seconds")
        public int carryCooldown = 2;
        @Comment("Carry: Grab range")
        public double carryRange = 3.0;
        @Comment("Carry: Largest size that can be carried compared to the user")
        public double carryMaxSize = 1.25;
        @Comment("Carry: % of flight speed taken away while carrying")
        public double carryFlightReduction = 0.15;

        public Wing() {
        }
    }

    public static class ZombieVirus extends ManasSubConfig {
        @Comment("Skill Mastery Points")
        public double masteryPoints = 2_500.0;

        @Comment("Zombie Creation: Aura cost")
        public double creationAuraCost = 200.0;
        @Comment("Zombie Creation: Cooldown in seconds")
        public int creationCooldown = 3;
        @Comment("Zombie Creation: Multiplier of the target's EP needed")
        public double epMultiplier = 5.0;
        @Comment("Zombie Creation: Chance a hit turns the target into a zombie")
        public double chance = 0.5;
        @Comment("Zombie Creation: Chance with mastery")
        public double chanceMastered = 1.0;
        @Comment("Zombie Creation: Chance against abnormal condition resistance")
        public double resistantChance = 0.25;
        @Comment("Zombie Creation: Chance against abnormal condition resistance with mastery")
        public double resistantChanceMastered = 0.5;
        @Comment("Zombie Creation: Chance against abnormal condition nullification")
        public double nullifiedChance = 0.12;
        @Comment("Zombie Creation: Chance against abnormal condition nullification with mastery")
        public double nullifiedChanceMastered = 0.25;
        @Comment("Zombie Creation: Seconds before a zombie dies")
        public int zombieSeconds = 180;
        @Comment("Zombie Creation: Max zombie count")
        public int maxZombies = 15;
        @Comment("Zombie Creation: Entities that cant become zombies")
        public List<String> blacklist = List.of("tensura:training_dummy");
        @Comment("Zombie Creation: Mods whose entities can't become zombies")
        public List<String> modBlacklist = List.of();

        @Comment("Zombification End: Aura cost")
        public double endAuraCost = 100.0;
        @Comment("Zombification End: Cooldown in seconds")
        public int endCooldown = 10;

        @Comment("Virus Cloud: Aura cost every second it's held")
        public double cloudAuraCost = 150.0;
        @Comment("Virus Cloud: Cooldown in seconds")
        public int cloudCooldown = 10;
        @Comment("Virus Cloud: Width of the cloud")
        public double cloudSize = 7.5;
        @Comment("Virus Cloud: Width of the cloud with mastery")
        public double cloudSizeMastered = 15.0;
        @Comment("Virus Cloud: Seconds between infection rolls for everything inside")
        public int cloudInfectSeconds = 2;

        @Comment("Horde Call: Aura cost")
        public double hordeAuraCost = 100.0;
        @Comment("Horde Call: Cooldown in seconds")
        public int hordeCooldown = 3;
        @Comment("Horde Call: Range of zombies that hear it")
        public double hordeRange = 64.0;

        public ZombieVirus() {
        }
    }

    public static class WaterPump extends ManasSubConfig {
        @Comment("Skill Mastery Points")
        public double masteryPoints = 2_500.0;
        @Comment("Water Affinity: Water boost added")
        public double waterBoost = 0.25;
        @Comment("Water Affinity: Water boost added with mastery")
        public double waterBoostMastered = 0.5;

        @Comment("Water Beam: Aura cost every second")
        public double beamAuraCost = 50.0;
        @Comment("Water Beam: Range")
        public double beamRange = 20.0;
        @Comment("Water Beam: Water damage")
        public double beamDamage = 50.0;
        @Comment("Water Beam: Ticks between hits")
        public int beamHitTicks = 10;

        @Comment("Hydro Cannon: Aura cost")
        public double cannonAuraCost = 500.0;
        @Comment("Hydro Cannon: Cooldown in seconds")
        public int cannonCooldown = 15;
        @Comment("Hydro Cannon: Water damage")
        public double cannonDamage = 350.0;
        @Comment("Hydro Cannon: Size of the water ball")
        public double cannonSize = 3.0;

        public WaterPump() {
        }
    }

    public static class WaterGun extends ManasSubConfig {
        @Comment("Skill Mastery Points")
        public double masteryPoints = 2_500.0;
        @Comment("Water Affinity: Water boost added")
        public double waterBoost = 0.5;
        @Comment("Water Affinity: Water boost added with mastery")
        public double waterBoostMastered = 1.5;

        @Comment("Spray: Aura cost every second")
        public double sprayAuraCost = 20.0;
        @Comment("Spray: Range")
        public double sprayRange = 10.0;
        @Comment("Spray: Water damage")
        public double sprayDamage = 15.0;
        @Comment("Spray: Ticks between hits")
        public int sprayHitTicks = 10;

        @Comment("Water Bullet: Aura cost")
        public double bulletAuraCost = 150.0;
        @Comment("Water Bullet: Cooldown in seconds")
        public int bulletCooldown = 3;
        @Comment("Water Bullet: Ticks spent charging")
        public int bulletChargeTicks = 10;
        @Comment("Water Bullet: Water damage")
        public double bulletDamage = 75.0;

        @Comment("Water Jet: Aura cost every second")
        public double jetAuraCost = 20.0;
        @Comment("Water Jet: Upward speed in blocks per second")
        public double jetLift = 20.0;

        public WaterGun() {
        }
    }

    public static class WaterControl extends ManasSubConfig {
        @Comment("Skill Mastery Points")
        public double masteryPoints = 2_500.0;
        @Comment("Water Affinity: Water boost added")
        public double waterBoost = 2.0;
        @Comment("Range of the water sources")
        public double waterRange = 8.0;
        @Comment("Water Ball: Water sources used")
        public int ballSourcesUsed = 1;
        @Comment("Suffocation: Water sources used")
        public int suffocationSourcesUsed = 1;
        @Comment("Tidal Wave: Water sources used")
        public int waveSourcesUsed = 1;

        @Comment("Water Ball: Aura cost")
        public double ballAuraCost = 200.0;
        @Comment("Water Ball: Cooldown in seconds")
        public int ballCooldown = 3;
        @Comment("Water Ball: Water damage")
        public double ballDamage = 100.0;
        @Comment("Water Ball: Water damage with mastery")
        public double ballDamageMastered = 150.0;

        @Comment("Suffocation: Aura cost")
        public double suffocationAuraCost = 400.0;
        @Comment("Suffocation: Cooldown in seconds")
        public int suffocationCooldown = 20;
        @Comment("Suffocation: Range")
        public double suffocationRange = 15.0;
        @Comment("Suffocation: Seconds the target is trapped")
        public int suffocationSeconds = 6;
        @Comment("Suffocation: Damage every second once the target is out of air")
        public double suffocationDamage = 20.0;

        @Comment("Tidal Wave: Aura cost")
        public double waveAuraCost = 500.0;
        @Comment("Tidal Wave: Cooldown in seconds")
        public int waveCooldown = 15;
        @Comment("Tidal Wave: Water damage")
        public double waveDamage = 150.0;
        @Comment("Tidal Wave: Water damage with mastery")
        public double waveDamageMastered = 225.0;
        @Comment("Tidal Wave: Width of the wave")
        public double waveWidth = 8.0;
        @Comment("Tidal Wave: Blocks the wave travels")
        public double waveDistance = 16.0;

        public WaterControl() {
        }
    }

    public static class Voyance extends ManasSubConfig {
        @Comment("Skill Mastery Points")
        public double masteryPoints = 2_500.0;
        @Comment("Voyance: Aura cost to activate")
        public double auraCost = 200.0;
        @Comment("Voyance: Sight range")
        public int sightRange = 24;
        @Comment("Voyance: Projectile dodge chance while active")
        public double dodgeChance = 50.0;

        public Voyance() {
        }
    }

    public static class ViralCosmos extends ManasSubConfig {
        @Comment("Skill Mastery Points")
        public double masteryPoints = 2_500.0;

        @Comment("Crop Growth: Width of the area crops grow faster in")
        public int cropRange = 10;
        @Comment("Crop Growth: Width of the area crops grow faster in with mastery")
        public int cropRangeMastered = 20;
        @Comment("Crop Growth: Crop growth multiplier")
        public double cropGrowth = 5.0;

        @Comment("Petal Release: Aura cost")
        public double releaseAuraCost = 200.0;
        @Comment("Petal Release: Cooldown in seconds")
        public int releaseCooldown = 5;
        @Comment("Petal Release: Range")
        public double releaseRange = 20.0;
        @Comment("Petal Release: Poison damage/healing")
        public double releaseDamage = 150.0;
        @Comment("Petal Release: Poison damage/healing with mastery")
        public double releaseDamageMastered = 300.0;

        @Comment("Petal Swarm: Aura cost")
        public double swarmAuraCost = 400.0;
        @Comment("Petal Swarm: Cooldown in seconds")
        public int swarmCooldown = 20;
        @Comment("Petal Swarm: Seconds the swarm lasts")
        public int swarmSeconds = 10;
        @Comment("Petal Swarm: Width of the swarm")
        public double swarmSize = 10.0;
        @Comment("Petal Swarm: Width of the swarm with mastery")
        public double swarmSizeMastered = 15.0;
        @Comment("Petal Swarm: Poison damage every second")
        public double swarmDamage = 50.0;
        @Comment("Petal Swarm: Poison damage every second with mastery")
        public double swarmDamageMastered = 100.0;
        @Comment("Petal Swarm: Healing every second")
        public double swarmHeal = 100.0;
        @Comment("Petal Swarm: Healing every second with mastery")
        public double swarmHealMastered = 200.0;

        @Comment("Flower Growth: Aura cost")
        public double growthAuraCost = 300.0;
        @Comment("Flower Growth: Cooldown in seconds")
        public int growthCooldown = 30;
        @Comment("Flower Growth: Range")
        public double growthRange = 10.0;
        @Comment("Flower Growth: Seconds the flower lasts")
        public int growthSeconds = 30;
        @Comment("Flower Growth: Width of the poison flower's gas")
        public double poisonGasSize = 5.0;
        @Comment("Flower Growth: Lethal poison damage every second from the smaller flowers")
        public double lethalPoisonDamage = 10.0;
        @Comment("Flower Growth: % of max HP added to the lethal poison damage")
        public double lethalPoisonPercent = 0.05;
        @Comment("Flower Growth: Slowness level on the poison flower's host")
        public int poisonSlowness = 1;
        @Comment("Flower Growth: Multiplier of MP and aura cost for the poison flower's host")
        public double poisonCostMultiplier = 2.0;
        @Comment("Flower Growth: Width of the healing flower's gas")
        public double healingGasSize = 5.0;
        @Comment("Flower Growth: Width of the healing flower's gas with mastery")
        public double healingGasSizeMastered = 10.0;
        @Comment("Flower Growth: Seconds between the healing flower's gas")
        public int healingGasSeconds = 5;
        @Comment("Flower Growth: % of max HP the healing gas takes")
        public double healingDrain = 0.05;
        @Comment("Flower Growth: % of max HP taken from targets with abnormal condition resistance")
        public double healingDrainResisted = 0.02;
        @Comment("Flower Growth: Damage the healing flower's host can take before it breaks")
        public double flowerHealth = 500.0;

        public ViralCosmos() {
        }
    }

    public static class ToolArms extends ManasSubConfig {
        @Comment("Skill Mastery Points")
        public double masteryPoints = 2_500.0;
        @Comment("Mining Boost: Mining speed added per arm")
        public double miningBoost = 0.25;
        @Comment("Mining Boost: Mining speed added per arm with mastery")
        public double miningBoostMastered = 0.5;
        @Comment("Parry: Chance for each arm to parry")
        public double parryChance = 0.05;
        @Comment("Parry: Chance for each arm to parry with mastery")
        public double parryChanceMastered = 0.1;

        @Comment("Arm Creation: Aura cost per arm")
        public double armAuraCost = 50.0;
        @Comment("Arm Creation: Cooldown in seconds")
        public int armCooldown = 0;

        public ToolArms() {
        }
    }

    public static class TongueTank extends ManasSubConfig {
        @Comment("Skill Mastery Points")
        public double masteryPoints = 2_500.0;

        @Comment("Tongue Tank: Aura cost")
        public double auraCost = 100.0;
        @Comment("Tongue Tank: Cooldown in seconds")
        public int cooldown = 2;
        @Comment("Tongue Tank: Max charge")
        public double maxCharge = 50.0;
        @Comment("Tongue Tank: Max charge with mastery")
        public double maxChargeMastered = 100.0;
        @Comment("Tongue Tank: Charge built up every second")
        public double chargePerSecond = 10.0;
        @Comment("Tongue Tank: Damage per charge")
        public double damagePerCharge = 5.0;
        @Comment("Tongue Tank: Range of the shot")
        public double range = 40.0;
        @Comment("Tongue Tank: Charge needed to explode")
        public double explosionCharge = 50.0;
        @Comment("Tongue Tank: Size of the explosion at that charge")
        public double explosionSize = 5.0;
        @Comment("Tongue Tank: Charge for every +1 explosion size")
        public double chargePerExplosionSize = 5.0;
        @Comment("Tongue Tank: Explosions break blocks")
        public boolean explosionBreaksBlocks = true;
        @Comment("Tongue Tank: Speed the user is knocked back per charge")
        public double recoilPerCharge = 0.03;
        @Comment("Tongue Tank: % of the shot's damage dealt as fire")
        public double fireDamagePercent = 0.5;
        @Comment("Tongue Tank: Seconds targets hit are set on fire for")
        public double burnSeconds = 3.0;
        @Comment("Ammo Regeneration: Most charge it builds up with mastery")
        public double ammoCap = 50.0;

        @Comment("Barrage Shot: Aura cost")
        public double barrageAuraCost = 150.0;
        @Comment("Barrage Shot: Cooldown in seconds")
        public int barrageCooldown = 4;
        @Comment("Barrage Shot: Number of shots")
        public int barrageShots = 3;
        @Comment("Barrage Shot: Charge each shot fires with")
        public double barrageCharge = 15.0;
        @Comment("Barrage Shot: Ticks between shots")
        public int barrageShotTicks = 4;

        @Comment("Point Blank: Aura cost")
        public double pointBlankAuraCost = 150.0;
        @Comment("Point Blank: Cooldown in seconds")
        public int pointBlankCooldown = 6;
        @Comment("Point Blank: Range to grab a target")
        public double pointBlankRange = 3.0;
        @Comment("Point Blank: Charge the shot hits as")
        public double pointBlankCharge = 35.0;
        @Comment("Point Blank: Charge the shot hits as with mastery")
        public double pointBlankChargeMastered = 70.0;

        @Comment("Air Dive: Landing speed needed for a shockwave")
        public double diveMinSpeed = 0.6;
        @Comment("Air Dive: Largest shockwave radius")
        public double diveMaxRadius = 15.0;
        @Comment("Air Dive: Shockwave radius per block of landing speed")
        public double diveRadiusPerSpeed = 2.5;
        @Comment("Air Dive: Shockwave damage per block of landing speed")
        public double diveDamagePerSpeed = 50.0;

        public TongueTank() {
        }
    }

    public static class PainBlocker extends ManasSubConfig {
        @Comment("Skill Mastery Points")
        public double masteryPoints = 2_500.0;

        @Comment("Damage Mitigation: Aura cost")
        public double mitigationAuraCost = 300.0;
        @Comment("Damage Mitigation: Cooldown in seconds")
        public int mitigationCooldown = 30;
        @Comment("Damage Mitigation: Seconds damage is stored for")
        public int mitigationSeconds = 15;
        @Comment("Damage Mitigation: Seconds damage is stored for with mastery")
        public int mitigationSecondsMastered = 30;

        public PainBlocker() {
        }
    }

    public static class FierceGains extends ManasSubConfig {
        @Comment("Skill Mastery Points")
        public double masteryPoints = 2_500.0;
        @Comment("Hardened Muscles: Armor added")
        public double armor = 15.0;
        @Comment("Hardened Muscles: Armor added with mastery")
        public double armorMastered = 30.0;

        @Comment("Body Block: Aura cost")
        public double blockAuraCost = 100.0;
        @Comment("Body Block: Max seconds it can be held")
        public int blockSeconds = 5;
        @Comment("Body Block: Cooldown in seconds")
        public int blockCooldown = 5;

        @Comment("Combat Pump: Damage taken for each stack")
        public double pumpDamagePerStackTaken = 50.0;
        @Comment("Combat Pump: Physical damage added per stack")
        public double pumpDamagePerStack = 25.0;
        @Comment("Combat Pump: Max stacks")
        public int pumpMaxStacks = 10;
        @Comment("Combat Pump: Max stacks with mastery")
        public int pumpMaxStacksMastered = 15;
        @Comment("Combat Pump: Seconds without being attacked before a stack is lost")
        public int pumpDecaySeconds = 10;

        @Comment("Power Roar: Aura cost")
        public double roarAuraCost = 500.0;
        @Comment("Power Roar: Cooldown in seconds")
        public int roarCooldown = 15;
        @Comment("Power Roar: Sound damage")
        public double roarDamage = 250.0;
        @Comment("Power Roar: Width of the area")
        public double roarSize = 5.0;
        @Comment("Power Roar: Width of the area with mastery")
        public double roarSizeMastered = 10.0;
        @Comment("Power Roar: Seconds targets are paralyzed")
        public int roarParalysisSeconds = 5;
        @Comment("Power Roar: Seconds targets are paralyzed with mastery")
        public int roarParalysisSecondsMastered = 10;
        @Comment("Power Roar: Combat Pump stacks gained")
        public int roarStacks = 2;
        @Comment("Power Roar: Combat Pump stacks gained with mastery")
        public int roarStacksMastered = 4;

        @Comment("Limit Break: Aura cost")
        public double limitBreakAuraCost = 2_000.0;
        @Comment("Limit Break: Cooldown in seconds")
        public int limitBreakCooldown = 600;
        @Comment("Limit Break: Seconds Combat Pump has no cap")
        public int limitBreakSeconds = 60;
        @Comment("Limit Break: Weakness level afterwards")
        public int limitBreakWeakness = 5;
        @Comment("Limit Break: Seconds of weakness, fragility and paralysis afterwards")
        public int limitBreakAfterSeconds = 300;

        @Comment("Stack Breaker: Aura cost")
        public double stackBreakerAuraCost = 500.0;
        @Comment("Stack Breaker: Cooldown in seconds")
        public int stackBreakerCooldown = 10;

        public FierceGains() {
        }
    }

    public static class MuscleExpansion extends ManasSubConfig {
        @Comment("Skill Mastery Points")
        public double masteryPoints = 2_500.0;
        @Comment("Big Muscles: Physical damage added")
        public double bigMusclesDamage = 20.0;
        @Comment("Grabs: Max size multiplier of the target")
        public double grabMaxSize = 1.5;
        @Comment("Grabs: Max size multiplier of the target with mastery")
        public double grabMaxSizeExpanded = 2.5;
        @Comment("Grabs: Reach")
        public double grabRange = 3.0;

        @Comment("Muscle Expansion: Aura cost")
        public double expansionAuraCost = 200.0;
        @Comment("Muscle Expansion: Arm size")
        public double expansionSize = 1.25;
        @Comment("Muscle Expansion: Arm size with mastery")
        public double expansionSizeMastered = 1.5;
        @Comment("Muscle Expansion: Physical damage multiplier")
        public double expansionDamage = 1.15;
        @Comment("Muscle Expansion: Physical damage multiplier with mastery")
        public double expansionDamageMastered = 1.3;

        @Comment("Muscle Armor: % of damage taken the expanded muscles absorb")
        public double muscleArmorReduction = 0.05;
        @Comment("Muscle Armor: % of damage taken the expanded muscles absorb with mastery")
        public double muscleArmorReductionMastered = 0.1;
        @Comment("Muscle Armor: Damage the muscles can absorb before they go back to normal")
        public double muscleArmorHealth = 600.0;
        @Comment("Muscle Armor: Cooldown in seconds after the muscles give out")
        public int muscleArmorBrokenCooldown = 30;

        @Comment("Slam: Aura cost")
        public double slamAuraCost = 300.0;
        @Comment("Slam: Cooldown in seconds")
        public int slamCooldown = 6;
        @Comment("Slam: Damage")
        public double slamDamage = 75.0;
        @Comment("Slam: Damage with mastery")
        public double slamDamageMastered = 150.0;
        @Comment("Slam: % of physical damage added")
        public double slamDamagePercent = 0.5;
        @Comment("Slam: Crater radius")
        public double craterRadius = 2.0;
        @Comment("Slam: Crater radius with mastery")
        public double craterRadiusMastered = 3.0;

        @Comment("Choke Hits: Aura cost every second")
        public double chokeAuraCost = 50.0;
        @Comment("Choke Hits: Ticks between each hit")
        public int chokeHitTicks = 8;
        @Comment("Choke Hits: % of physical damage each hit deals")
        public double chokeDamagePercent = 0.5;

        @Comment("Arm Propulsion: Aura cost")
        public double propulsionAuraCost = 150.0;
        @Comment("Arm Propulsion: Cooldown in seconds")
        public int propulsionCooldown = 4;
        @Comment("Arm Propulsion: Distance launched")
        public double propulsionDistance = 30.0;
        @Comment("Arm Propulsion: % of the distance when used in the air with mastery")
        public double propulsionAirShare = 0.5;
        @Comment("Arm Propulsion: Distance multiplier while the muscles are expanded")
        public double propulsionExpandedMultiplier = 2.0;

        public MuscleExpansion() {
        }
    }

    public static class TwinImpact extends ManasSubConfig {
        @Comment("Skill Mastery Points")
        public double masteryPoints = 2_500.0;

        @Comment("Twin Impact: % of the damage the first hit deals")
        public double firstHitDamage = 0.75;
        @Comment("Twin Impact: % of the original damage the second impact deals")
        public double secondHitDamage = 1.25;
        @Comment("Twin Impact: % of the original damage the second impact deals with mastery")
        public double secondHitDamageMastered = 1.5;
        @Comment("Twin Impact: Seconds before the second impact")
        public double secondHitSeconds = 2.0;

        @Comment("Stored Echo: Targets marked at once")
        public int echoMarks = 1;
        @Comment("Stored Echo: Targets marked at once with mastery")
        public int echoMarksMastered = 3;
        @Comment("Stored Echo: Range marks are removed at")
        public double echoRange = 64.0;
        @Comment("Follow Up: % of extra damage marked targets take")
        public double followUpDamage = 0.15;

        @Comment("Pulling Strike: Aura cost")
        public double pullAuraCost = 200.0;
        @Comment("Pulling Strike: Cooldown in seconds")
        public int pullCooldown = 6;
        @Comment("Pulling Strike: Range to a marked target")
        public double pullRange = 32.0;
        @Comment("Pulling Strike: % of the way back the target is pulled")
        public double pullShare = 0.7;
        @Comment("Pulling Strike: Blocks the target stops short of the user")
        public double pullStopDistance = 3.0;

        public TwinImpact() {
        }
    }

    public static class Traject extends ManasSubConfig {
        @Comment("Skill Mastery Points")
        public double masteryPoints = 2_500.0;

        @Comment("Attack Redirect: Aura cost")
        public double redirectAuraCost = 200.0;
        @Comment("Attack Redirect: Cooldown in seconds")
        public int redirectCooldown = 20;
        @Comment("Attack Redirect: Seconds projectiles are sent back")
        public int redirectSeconds = 5;
        @Comment("Attack Redirect: Seconds projectiles are sent back with mastery")
        public int redirectSecondsMastered = 10;

        @Comment("Forced Vector: Aura cost")
        public double forcedVectorAuraCost = 300.0;
        @Comment("Forced Vector: Cooldown in seconds")
        public int forcedVectorCooldown = 10;
        @Comment("Forced Vector: Range")
        public double forcedVectorRange = 24.0;
        @Comment("Forced Vector: Speed the target is sent at")
        public double forcedVectorSpeed = 2.5;
        @Comment("Forced Vector: Damage is block hardness X speed in blocks per second X this")
        public double forcedVectorDamageScale = 1.0;
        @Comment("Forced Vector: Hardness used for unbreakable blocks")
        public double forcedVectorUnbreakableHardness = 50.0;

        @Comment("Ricochet Shot: Aura cost")
        public double ricochetAuraCost = 150.0;
        @Comment("Ricochet Shot: Cooldown in seconds")
        public int ricochetCooldown = 8;
        @Comment("Ricochet Shot: Range to bounce to the next target")
        public double ricochetRange = 8.0;
        @Comment("Ricochet Shot: Range to bounce to the next target with mastery")
        public double ricochetRangeMastered = 16.0;

        @Comment("Trajectory Change: Aura cost")
        public double markAuraCost = 100.0;
        @Comment("Trajectory Change: Cooldown in seconds")
        public int markCooldown = 3;
        @Comment("Trajectory Change: Range to mark a target")
        public double markRange = 64.0;

        public Traject() {
        }
    }

    public static class TreeFrog extends ManasSubConfig {
        @Comment("Skill Mastery Points")
        public double masteryPoints = 2_500.0;

        @Comment("Webbed Feet: Swim speed added")
        public double swimSpeed = 1.0;

        @Comment("Toxin Skin: Seconds of fatal poison")
        public int toxinSeconds = 5;
        @Comment("Toxin Skin: Fatal poison level")
        public int toxinAmplifier = 1;
        @Comment("Toxin Skin: Fatal poison level with mastery")
        public int toxinAmplifierMastered = 2;

        @Comment("Poison Boost: Poison boost added")
        public double poisonBoost = 1.0;
        @Comment("Toxic Hands: % of the user's damage dealt as poison damage")
        public double toxicHandsShare = 1.0;

        @Comment("Climb: Aura cost")
        public double climbAuraCost = 20.0;

        @Comment("Camouflage: Aura cost")
        public double camouflageAuraCost = 150.0;
        @Comment("Camouflage: Cooldown in seconds")
        public int camouflageCooldown = 10;
        @Comment("Camouflage: Seconds it lasts")
        public int camouflageSeconds = 30;
        @Comment("Camouflage: Presence Concealment level")
        public int camouflageLevel = 2;

        @Comment("Tongue Snatch: Aura cost")
        public double tongueAuraCost = 150.0;
        @Comment("Tongue Snatch: Cooldown in seconds")
        public int tongueCooldown = 6;
        @Comment("Tongue Snatch: Range")
        public double tongueRange = 15.0;
        @Comment("Tongue Snatch: Range with mastery")
        public double tongueRangeMastered = 30.0;
        @Comment("Tongue Slam: Cooldown in seconds")
        public int tongueSlamCooldown = 12;
        @Comment("Tongue Slam: Damage")
        public double tongueSlamDamage = 25.0;
        @Comment("Tongue Slam: Damage added per hardness of the block it's slammed onto")
        public double tongueSlamHardnessMultiplier = 2.0;
        @Comment("Tongue Slam: Damage added per hardness of the block it's slammed onto with mastery")
        public double tongueSlamHardnessMultiplierMastered = 3.0;
        @Comment("Tongue Slam: Seconds of fatal poison afterwards")
        public int tongueSlamPoisonSeconds = 15;

        public TreeFrog() {
        }
    }

    public static class Tripod extends ManasSubConfig {
        @Comment("Skill Mastery Points")
        public double masteryPoints = 2_500.0;

        @Comment("Grounded Guard: Armor while on the ground")
        public double groundedArmor = 15.0;
        @Comment("Third Leg: % of movement speed added")
        public double thirdLegSpeed = 0.33;

        @Comment("Defensive Stance: Aura cost")
        public double stanceAuraCost = 200.0;
        @Comment("Defensive Stance: Cooldown in seconds")
        public int stanceCooldown = 12;
        @Comment("Defensive Stance: Seconds the counter window lasts")
        public double stanceSeconds = 3.0;
        @Comment("Defensive Stance: Seconds the counter window lasts with mastery")
        public double stanceSecondsMastered = 5.0;

        @Comment("Pin and Stomp: Aura cost")
        public double stompAuraCost = 150.0;
        @Comment("Pin and Stomp: Cooldown in seconds")
        public int stompCooldown = 6;
        @Comment("Pin and Stomp: Range to the target")
        public double stompRange = 4.0;
        @Comment("Pin and Stomp: Physical attack damage multiplier")
        public double stompDamage = 1.25;
        @Comment("Pin and Stomp: Seconds the target stays pinned")
        public double pinSeconds = 2.0;

        public Tripod() {
        }
    }

    public static class Warping extends ManasSubConfig {
        @Comment("Skill Mastery Points")
        public double masteryPoints = 2_500.0;
        @Comment("Spatial Boost: Space boost added")
        public double spaceBoost = 1.0;
        @Comment("Warping: Entity allies have to be within this range to warp / be warped")
        public double allyRange = 30.0;

        @Comment("Warping: Aura cost per warp")
        public double warpAuraCost = 500.0;
        @Comment("Warping: Cooldown in seconds")
        public int warpCooldown = 5;
        @Comment("Warping: Seconds warp takes to activate")
        public double warpActivationSeconds = 1.5;

        @Comment("Goop Defense: Aura cost per projectile")
        public double goopAuraCost = 5_000.0;
        @Comment("Goop Defense: Radius that projectiles get absorbed")
        public double goopRadius = 7.0;

        @Comment("Emergency Exit: Cooldown in seconds")
        public int emergencyCooldown = 300;
        @Comment("Emergency Exit: % of max HP the user is left with")
        public double emergencyHealth = 0.1;

        public Warping() {
        }
    }

    public static class NewOrder extends ManasSubConfig {
        @Comment("Skill Mastery Points")
        public double masteryPoints = 5_000.0;

        @Comment("Say My Name: Aura cost to call out a name")
        public double nameAuraCost = 100.0;
        @Comment("Say My Name: Cooldown in seconds")
        public int nameCooldown = 1;
        @Comment("Say My Name: Seconds a called out name stays ready for a rule")
        public int nameMemorySeconds = 30;

        @Comment("Rules: Aura cost to make a rule")
        public double ruleAuraCost = 4_000.0;
        @Comment("Rules: Cooldown in seconds after making a rule")
        public int ruleCooldown = 2;

        @Comment("Harden Into My Shape: Ticks after the user's hit that the air copy attacks")
        public int hardenDelayTicks = 10;
        @Comment("Harden Into My Shape: % of the user's melee damage the air copy deals as wind damage")
        public double hardenDamageMultiplier = 1.15;
        @Comment("Harden Into My Shape: Size of the air copy compared to the user")
        public double hardenSize = 4.0;


        @Comment("No Longer Exist: Range")
        public double vacuumRange = 32.0;
        @Comment("No Longer Exist: Radius of the vacuum")
        public double vacuumRadius = 20.0;
        @Comment("No Longer Exist: Seconds the vacuum lasts")
        public int vacuumSeconds = 10;
        @Comment("No Longer Exist: Cooldown in seconds")
        public int vacuumCooldown = 7;
        @Comment("No Longer Exist: Aura cost per vacuum")
        public double vacuumAuraCost = 5_000.0;
        @Comment("No Longer Exist: Air taken each tick")
        public int vacuumAirDrain = 15;
        @Comment("No Longer Exist: Ticks between suffocation hits")
        public int vacuumDamageInterval = 10;
        @Comment("No Longer Exist: Suffocation damage per hit")
        public double vacuumDamage = 2.0;
        @Comment("No Longer Exist: % of max HP added to each suffocation hit")
        public double vacuumHealthDamage = 0.05;

        @Comment("The Air Will Restrain You: Range")
        public double restrainRange = 25.0;
        @Comment("The Air Will Restrain You: Seconds the cage traps the target")
        public int restrainSeconds = 7;
        @Comment("The Air Will Restrain You: Cooldown in seconds")
        public int restrainCooldown = 15;
        @Comment("The Air Will Restrain You: Aura cost")
        public double restrainAuraCost = 1_000.0;

        @Comment("The Air Will Explode: Range")
        public double explodeRange = 45.0;
        @Comment("The Air Will Explode: Width of the explosion")
        public double explodeSize = 10.0;
        @Comment("The Air Will Explode: Wind damage")
        public double explodeDamage = 150.0;
        @Comment("The Air Will Explode: Cooldown in seconds")
        public int explodeCooldown = 2;
        @Comment("The Air Will Explode: Aura cost")
        public double explodeAuraCost = 500.0;

        @Comment("The Air Will Protect Me: Barrier HP")
        public double protectHealth = 500.0;
        @Comment("The Air Will Protect Me: Barrier HP with mastery")
        public double protectHealthMastered = 1_000.0;
        @Comment("The Air Will Protect Me: Cooldown in seconds")
        public int protectCooldown = 30;
        @Comment("The Air Will Protect Me: Aura cost")
        public double protectAuraCost = 2_000.0;

        @Comment("The Air Is My Weapon: % of physical damage each punch deals as wind damage")
        public double weaponDamagePercent = 0.75;
        @Comment("The Air Is My Weapon: Arms")
        public int weaponArms = 6;
        @Comment("The Air Is My Weapon: Punches each arm throws")
        public int weaponPunches = 2;
        @Comment("The Air Is My Weapon: Range")
        public double weaponRange = 6.0;
        @Comment("The Air Is My Weapon: Cooldown in seconds")
        public int weaponCooldown = 6;
        @Comment("The Air Is My Weapon: Aura cost")
        public double weaponAuraCost = 1_500.0;

        @Comment("Enhance My Form: Melee damage added")
        public double enhanceAttackDamage = 250.0;
        @Comment("Enhance My Form: Armor added")
        public double enhanceArmor = 70.0;
        @Comment("Enhance My Form: Size added")
        public double enhanceScale = 0.25;
        @Comment("Enhance My Form: % of damage added to every rule's attacks")
        public double enhanceRuleDamagePercent = 0.5;
        @Comment("Enhance My Form: Body Of Air damage reduction")
        public double enhanceBodyDamageReduction = 0.5;

        @Comment("Soul Will Not Degrade: Soul damage reduction")
        public double soulDamageMultiplier = 0.5;

        @Comment("To Become Unseen: Presence concealment added")
        public double unseenConcealment = 2.0;
        @Comment("To See All: Presence sense added")
        public double seeAllPresenceSense = 2.0;

        @Comment("My Body Will Heal: Infinite Regeneration's magicule cost reduction")
        public double healCostReduction = 0.5;

        @Comment("Weakness: % of the target's damage taken away")
        public double weaknessDamageReduction = 0.15;

        @Comment("Crumble: % of the target's armor taken away")
        public double crumbleArmorReduction = 0.5;

        @Comment("Can Not Move: Seconds before the rule ends, just for balancing")
        public int noMoveSeconds = 15;

        @Comment("Will Die: Multiplier of the target's EP the user needs to use")
        public double willDieEpMultiplier = 5.0;

        @Comment("New Order Rebel: Seconds it keeps destroying quirks, one per second")
        public int rebelSeconds = 60;

        @Comment("Become My Shield: Range a projectile must be to create a wall")
        public double shieldRange = 10.0;
        @Comment("Become My Shield: Aura cost per wall")
        public double shieldAuraCost = 200.0;
        @Comment("Become My Shield: Seconds a wall last")
        public int shieldWallSeconds = 3;
        @Comment("Become My Shield: Wall height")
        public int shieldWallHeight = 3;
        @Comment("Become My Shield: Wall width")
        public int shieldWallWidth = 3;

        @Comment("Become My Fist: % of the user's melee damage each of the two fists deals as earth damage")
        public double fistDamageMultiplier = 0.75;
        @Comment("Become My Fist: Cooldown in seconds")
        public int fistCooldown = 1;

        @Comment("The Ground Is Slippery: Width of the area")
        public double slipperySize = 50.0;

        @Comment("The Ground Is Elastic: Width of the area")
        public double elasticSize = 50.0;
        @Comment("The Ground Is Elastic: Jump strength added")
        public double elasticJumpStrength = 0.3;

        @Comment("The Ground Isn't Affected By Gravity: Width of the area")
        public double noFallSize = 50.0;

        @Comment("The Ground Is Spiky: Range")
        public double spikyRange = 30.0;
        @Comment("The Ground Is Spiky: Spikes")
        public int spikyCount = 1;
        @Comment("The Ground Is Spiky: Spikes with mastery")
        public int spikyCountMastered = 3;
        @Comment("The Ground Is Spiky: Earth damage per spike")
        public double spikyDamage = 150.0;
        @Comment("The Ground Is Spiky: Earth damage per spike with mastery")
        public double spikyDamageMastered = 250.0;
        @Comment("The Ground Is Spiky: Cooldown in seconds")
        public int spikyCooldown = 6;
        @Comment("The Ground Is Spiky: Aura cost")
        public double spikyAuraCost = 500.0;

        @Comment("Thunder Strike: Aura cost")
        public double thunderAuraCost = 3_000.0;
        @Comment("Thunder Strike: Cooldown in seconds")
        public int thunderCooldown = 10;
        @Comment("Thunder Strike: Lightning damage")
        public double thunderDamage = 400.0;
        @Comment("Thunder Strike: Range")
        public double thunderRange = 40.0;

        @Comment("Solar Beam: Aura cost")
        public double solarAuraCost = 3_000.0;
        @Comment("Solar Beam: Cooldown in seconds")
        public int solarCooldown = 15;
        @Comment("Solar Beam: Damage")
        public double solarBeamDamage = 100.0;
        @Comment("Solar Beam: Range in blocks")
        public double solarBeamRange = 30.0;
        @Comment("Solar Beam: Seconds the beam fires")
        public int solarBeamSeconds = 4;

        @Comment("Body of Air: Aura cost")
        public double bodyAuraCost = 2_000.0;
        @Comment("Body of Air: Multiplier of the player's HP the construct has")
        public double bodyHealthMultiplier = 10.0;
        @Comment("Body of Air: Cooldown in seconds after the construct is broken")
        public int bodyBreakCooldown = 180;
        @Comment("Body of Air: Cooldown in seconds after exiting")
        public int bodyExitCooldown = 5;
        @Comment("Body of Air: Wind boost added while inside")
        public double bodyWindBoost = 1.0;
        @Comment("Body of Air: Seconds between the construct healing itself")
        public int bodyRegenSeconds = 5;
        @Comment("Body of Air: % of the construct's max HP healed")
        public double bodyRegenPercent = 0.05;
        @Comment("Body of Air: Seconds out of combat before the construct starts healing")
        public int bodyCombatSeconds = 10;

        @Comment("Fist Bump To The Earth: Aura cost")
        public double fistBumpAuraCost = 4_000.0;
        @Comment("Fist Bump To The Earth: Cooldown in seconds")
        public int fistBumpCooldown = 15;
        @Comment("Fist Bump To The Earth: % of physical damage dealt as wind damage")
        public double fistBumpDamagePercent = 150.0;
        @Comment("Fist Bump To The Earth: Width of the explosion")
        public double fistBumpSize = 25.0;
        @Comment("Fist Bump To The Earth: Height of the explosion")
        public double fistBumpHeight = 15.0;
        @Comment("Fist Bump To The Earth: Shatters the ground?")
        public boolean fistBumpBreaksBlocks = true;

        @Comment("Air Spear: Aura cost")
        public double spearAuraCost = 3_000.0;
        @Comment("Air Spear: Cooldown in seconds")
        public int spearCooldown = 15;
        @Comment("Air Spear: Wind damage")
        public double spearDamage = 750.0;
        @Comment("Air Spear: Width of the area the spear hits")
        public double spearSize = 5.0;
        @Comment("Air Spear: Width of the area the spear hits with mastery")
        public double spearSizeMastered = 8.0;
        @Comment("Air Spear: Width of the shockwave")
        public double spearShockwaveSize = 15.0;
        @Comment("Air Spear: Width of the shockwave with mastery")
        public double spearShockwaveSizeMastered = 24.0;
        @Comment("Air Spear: % of the spear's damage the shockwave deals")
        public double spearShockwaveDamagePercent = 0.75;

        @Comment("Wind Clap: Aura cost")
        public double clapAuraCost = 3_000.0;
        @Comment("Wind Clap: Cooldown in seconds")
        public int clapCooldown = 15;
        @Comment("Wind Clap: Wind damage")
        public double clapDamage = 600.0;
        @Comment("Wind Clap: Range")
        public double clapRange = 15.0;
        @Comment("Wind Clap: Blocks the target is knocked away")
        public double clapKnockback = 25.0;

        public NewOrder() {
        }
    }

    public static class Blueflame extends ManasSubConfig {
        @Comment("Skill Mastery Points")
        public double masteryPoints = 5_000.0;

        @Comment("Cold Tolerance: Flame boost added")
        public double flameBoost = 2.0;
        @Comment("Cold Tolerance: Heat where the user's flames start burning them")
        public double burnHeat = 60.0;
        @Comment("Cold Tolerance: % of max HP the user's flames burn them for each second")
        public double burnHealthDamage = 0.02;
        @Comment("Cold Tolerance: % of max HP the user's flames burn them for each second while overheated")
        public double overheatHealthDamage = 0.05;
        @Comment("Cold Tolerance: Heat lost each second")
        public double heatLoss = 6.0;
        @Comment("Cold Tolerance: Seconds without using flames before heat starts dropping")
        public int coolSeconds = 3;
        @Comment("Cold Tolerance: Heat the user has to cool down to before they stop overheating")
        public double overheatRecoverHeat = 40.0;
        @Comment("Cold Tolerance: Heat lost per cold gained from Frost")
        public double frostHeatReduction = 1.0;

        @Comment("Enhanced Flames: % of flame damage dealt again as soul damage")
        public double soulDamagePercent = 0.25;

        @Comment("Flashfire Fist: Aura cost")
        public double fistAuraCost = 1_000.0;
        @Comment("Flashfire Fist: Flame damage per second")
        public double fistDamage = 50.0;
        @Comment("Flashfire Fist: Heat damage per second")
        public double fistHeatDamage = 50.0;
        @Comment("Flashfire Fist: Range")
        public double fistRange = 30.0;
        @Comment("Flashfire Fist: Width of the beam")
        public double fistSize = 1.4;
        @Comment("Flashfire Fist: Seconds it can be held before overheating")
        public int fistSeconds = 5;
        @Comment("Flashfire Fist: Heat gained each second")
        public double fistHeat = 8.0;
        @Comment("Flashfire Fist: Heat gained each second past the hold limit")
        public double fistOverHeat = 40.0;
        @Comment("Flashfire Fist: Cooldown in seconds")
        public int fistCooldown = 7;

        @Comment("Jet Burn: Aura cost")
        public double jetAuraCost = 1_500.0;
        @Comment("Jet Burn: Range")
        public double jetRange = 32.0;
        @Comment("Jet Burn: Flame damage added to the user's melee damage")
        public double jetDamage = 150.0;
        @Comment("Jet Burn: Speed in blocks per second")
        public double jetSpeed = 40.0;
        @Comment("Jet Burn: Blocks the target is knocked away")
        public double jetKnockback = 4.0;
        @Comment("Jet Burn: Heat gained")
        public double jetHeat = 10.0;
        @Comment("Jet Burn: Cooldown in seconds")
        public int jetCooldown = 30;

        @Comment("Vanishing Fist: Aura cost")
        public double vanishAuraCost = 2_000.0;
        @Comment("Vanishing Fist: Flame damage")
        public double vanishDamage = 300.0;
        @Comment("Vanishing Fist: % of the user's melee damage added")
        public double vanishDamagePercent = 0.5;
        @Comment("Vanishing Fist: Range")
        public double vanishRange = 6.0;
        @Comment("Vanishing Fist: Radius of the explosion")
        public double vanishRadius = 3.0;
        @Comment("Vanishing Fist: Width of the fist")
        public double vanishSize = 1.8;
        @Comment("Vanishing Fist: Heat gained")
        public double vanishHeat = 15.0;
        @Comment("Vanishing Fist: Cooldown in seconds")
        public int vanishCooldown = 20;

        @Comment("Hell Spider: Aura cost")
        public double spiderAuraCost = 1_000.0;
        @Comment("Hell Spider: Flame damage")
        public double spiderDamage = 100.0;
        @Comment("Hell Spider: Heat damage")
        public double spiderHeatDamage = 100.0;
        @Comment("Hell Spider: Range")
        public double spiderRange = 7.0;
        @Comment("Hell Spider: Width of the swipe")
        public double spiderSize = 6.0;
        @Comment("Hell Spider: Seconds the claw marks burn on the ground")
        public int spiderMarkSeconds = 6;
        @Comment("Hell Spider: Heat gained")
        public double spiderHeat = 8.0;
        @Comment("Hell Spider: Cooldown in seconds")
        public int spiderCooldown = 12;

        @Comment("Hell Minefield: Aura cost")
        public double minefieldAuraCost = 2_000.0;
        @Comment("Hell Minefield: Radius")
        public double minefieldRadius = 15.0;
        @Comment("Hell Minefield: Flame damage per second")
        public double minefieldDamage = 100.0;
        @Comment("Hell Minefield: Seconds each pillar lasts")
        public int minefieldPillarSeconds = 5;
        @Comment("Hell Minefield: Ticks between pillars")
        public int minefieldInterval = 5;
        @Comment("Hell Minefield: Height of each pillar")
        public double minefieldPillarHeight = 6.0;
        @Comment("Hell Minefield: Most pillars up at once")
        public int minefieldPillarCount = 24;
        @Comment("Hell Minefield: Heat gained each second")
        public double minefieldHeat = 4.0;
        @Comment("Hell Minefield: Cooldown in seconds")
        public int minefieldCooldown = 10;

        @Comment("Prominence Burn: Aura cost")
        public double prominenceAuraCost = 10_000.0;
        @Comment("Prominence Burn: Seconds to charge")
        public int prominenceChargeSeconds = 10;
        @Comment("Prominence Burn: Flame damage")
        public double prominenceDamage = 250.0;
        @Comment("Prominence Burn: Range")
        public double prominenceRange = 60.0;
        @Comment("Prominence Burn: Width of the beam")
        public double prominenceSize = 5.0;
        @Comment("Prominence Burn: Seconds the beam lasts")
        public double prominenceSeconds = 1.5;
        @Comment("Prominence Burn: Seconds Infinite Regeneration acts as Ultraspeed Regeneration")
        public int prominenceRegenSeconds = 30;
        @Comment("Prominence Burn: Cooldown in seconds")
        public int prominenceCooldown = 60;

        @Comment("Phosphor: Aura cost")
        public double phosphorAuraCost = 5_000.0;
        @Comment("Phosphor: Seconds the form lasts")
        public int phosphorSeconds = 180;
        @Comment("Phosphor: Flame boost added")
        public double phosphorFlameBoost = 1.5;
        @Comment("Phosphor: % of flame damage dealt again as soul damage")
        public double phosphorSoulDamagePercent = 1.0;
        @Comment("Phosphor: % of max HP the user's flames burn them for each second")
        public double phosphorHealthDamage = 0.01;
        @Comment("Phosphor: % of max soul HP the user loses each second")
        public double phosphorSoulHealthDamage = 0.01;
        @Comment("Phosphor: Cooldown in seconds after the form ends")
        public int phosphorCooldown = 300;

        public Blueflame() {
        }
    }

    public static class Hellflame extends ManasSubConfig {
        @Comment("Skill Mastery Points")
        public double masteryPoints = 5_000.0;

        @Comment("High Heat Tolerance: % of flame and heat damage taken away")
        public double heatReduction = 0.5;

        @Comment("Overheat: Heat lost each second")
        public double heatLoss = 5.0;
        @Comment("Overheat: Heat lost each second while cooling off in water, rain or from cold")
        public double coolingHeatLoss = 20.0;
        @Comment("Overheat: Seconds without using flames before heat starts dropping")
        public int coolSeconds = 3;
        @Comment("Overheat: Heat lost per cold gained from Frost")
        public double frostHeatReduction = 1.0;
        @Comment("Overheat: Heat the user has to cool down to before they stop overheating")
        public double overheatRecoverHeat = 40.0;
        @Comment("Overheat: % of movement kept while overheated")
        public double overheatMovePercent = 0.45;
        @Comment("Overheat: Seconds water or cold hits cool the user")
        public int coolingSeconds = 5;
        @Comment("Overheat: % of damage taken away from the user's attacks while cooling")
        public double coolingReduction = 0.25;

        @Comment("Flame On: Flame boost added")
        public double flameBoost = 2.0;
        @Comment("Flame On: Flight speed multiplier")
        public double flightSpeedMultiplier = 1.25;
        @Comment("Flame On: Speed in blocks per second")
        public double boostSpeed = 50.0;

        @Comment("Flashfire Fist: Aura cost")
        public double fistAuraCost = 1_000.0;
        @Comment("Flashfire Fist: Flame damage per second")
        public double fistDamage = 50.0;
        @Comment("Flashfire Fist: Heat damage per second")
        public double fistHeatDamage = 50.0;
        @Comment("Flashfire Fist: Range")
        public double fistRange = 30.0;
        @Comment("Flashfire Fist: Width of the beam")
        public double fistSize = 1.4;
        @Comment("Flashfire Fist: Seconds it can be held before overheating")
        public int fistSeconds = 10;
        @Comment("Flashfire Fist: Heat gained each second")
        public double fistHeat = 5.0;
        @Comment("Flashfire Fist: Heat gained each second past the hold limit")
        public double fistOverHeat = 40.0;
        @Comment("Flashfire Fist: Cooldown in seconds")
        public int fistCooldown = 7;

        @Comment("Jet Burn: Aura cost")
        public double jetAuraCost = 1_500.0;
        @Comment("Jet Burn: Range")
        public double jetRange = 32.0;
        @Comment("Jet Burn: Flame damage added to the user's melee damage")
        public double jetDamage = 150.0;
        @Comment("Jet Burn: Speed in blocks per second")
        public double jetSpeed = 40.0;
        @Comment("Jet Burn: Blocks the target is knocked away")
        public double jetKnockback = 4.0;
        @Comment("Jet Burn: Heat gained")
        public double jetHeat = 10.0;
        @Comment("Jet Burn: Cooldown in seconds")
        public int jetCooldown = 30;
        @Comment("Jet Burn Grab: Aura cost")
        public double grabAuraCost = 3_000.0;
        @Comment("Jet Burn Grab: Flame damage per hit")
        public double grabDamage = 20.0;
        @Comment("Jet Burn Grab: Seconds between hits")
        public double grabHitSeconds = 0.25;
        @Comment("Jet Burn Grab: Seconds the target is held")
        public double grabSeconds = 5.0;
        @Comment("Jet Burn Grab: Seconds before the flames turn blue")
        public double grabBlueSeconds = 2.5;
        @Comment("Jet Burn Grab: Damage multiplier on blue flames")
        public double grabBlueMultiplier = 1.5;
        @Comment("Jet Burn Grab: Targets taller than this % of the user cant be lifted")
        public double grabSizePercent = 1.25;
        @Comment("Jet Burn Grab: Blocks the target is lifted")
        public double grabLift = 0.6;
        @Comment("Jet Burn Grab: Heat gained")
        public double grabHeat = 25.0;
        @Comment("Jet Burn Grab: Cooldown in seconds")
        public int grabCooldown = 45;

        @Comment("Ignited Arrow: Aura cost")
        public double arrowAuraCost = 300.0;
        @Comment("Ignited Arrow: Flame damage")
        public double arrowDamage = 100.0;
        @Comment("Ignited Arrow: Speed in blocks per second")
        public double arrowSpeed = 120.0;
        @Comment("Ignited Arrow: Heat gained")
        public double arrowHeat = 3.0;
        @Comment("Ignited Arrow: Cooldown in seconds")
        public int arrowCooldown = 2;
        @Comment("Ignited Arrow Volley: Aura cost")
        public double volleyAuraCost = 1_500.0;
        @Comment("Ignited Arrow Volley: Flame damage per arrow")
        public double volleyDamage = 50.0;
        @Comment("Ignited Arrow Volley: Arrows")
        public int volleyArrows = 8;
        @Comment("Ignited Arrow Volley: Heat gained")
        public double volleyHeat = 10.0;
        @Comment("Ignited Arrow Volley: Cooldown in seconds")
        public int volleyCooldown = 10;

        @Comment("Hell Spider: Aura cost")
        public double spiderAuraCost = 1_000.0;
        @Comment("Hell Spider: Flame damage")
        public double spiderDamage = 100.0;
        @Comment("Hell Spider: Heat damage")
        public double spiderHeatDamage = 100.0;
        @Comment("Hell Spider: Range")
        public double spiderRange = 7.0;
        @Comment("Hell Spider: Width of the swipe")
        public double spiderSize = 6.0;
        @Comment("Hell Spider: Seconds the claw marks burn the ground")
        public int spiderMarkSeconds = 6;
        @Comment("Hell Spider: Heat gained")
        public double spiderHeat = 8.0;
        @Comment("Hell Spider: Cooldown in seconds")
        public int spiderCooldown = 12;
        @Comment("Hellfire Curtain: Aura cost")
        public double curtainAuraCost = 2_500.0;
        @Comment("Hellfire Curtain: Flame damage")
        public double curtainDamage = 250.0;
        @Comment("Hellfire Curtain: Range")
        public double curtainRange = 18.0;
        @Comment("Hellfire Curtain: Width of the blanket")
        public double curtainSize = 8.0;
        @Comment("Hellfire Curtain: Seconds spent pulling flames")
        public double curtainChargeSeconds = 0.75;
        @Comment("Hellfire Curtain: Speed in blocks per second")
        public double curtainSpeed = 24.0;
        @Comment("Hellfire Curtain: Heat gained")
        public double curtainHeat = 15.0;
        @Comment("Hellfire Curtain: Cooldown in seconds")
        public int curtainCooldown = 20;

        @Comment("Flare Circle: Aura cost")
        public double flareAuraCost = 5_000.0;
        @Comment("Flare Circle: Range")
        public double flareRange = 40.0;
        @Comment("Flare Circle: Flame damage")
        public double flareDamage = 200.0;
        @Comment("Flare Circle: Radius of the explosion")
        public double flareRadius = 4.0;
        @Comment("Flare Circle: Seconds the pillar burns before exploding")
        public double flareSeconds = 1.5;
        @Comment("Flare Circle: Heat gained")
        public double flareHeat = 20.0;
        @Comment("Flare Circle: Cooldown in seconds")
        public int flareCooldown = 120;
        @Comment("Hellfire Storm: Aura cost")
        public double stormAuraCost = 5_000.0;
        @Comment("Hellfire Storm: Flame damage per hit")
        public double stormDamage = 150.0;
        @Comment("Hellfire Storm: Seconds between hits on the same target")
        public double stormHitSeconds = 0.75;
        @Comment("Hellfire Storm: Radius of the tornado")
        public double stormRadius = 8.0;
        @Comment("Hellfire Storm: Height of the tornado")
        public double stormHeight = 18.0;
        @Comment("Hellfire Storm: Distance past the tornado that pulls targets in")
        public double stormPullRange = 10.0;
        @Comment("Hellfire Storm: Seconds before the tornado explodes")
        public double stormSeconds = 4.0;
        @Comment("Hellfire Storm: Flame damage of the explosion")
        public double stormExplosionDamage = 150.0;
        @Comment("Hellfire Storm: Radius of the explosion")
        public double stormExplosionRadius = 14.0;
        @Comment("Hellfire Storm: Heat gained")
        public double stormHeat = 25.0;
        @Comment("Hellfire Storm: Cooldown in seconds")
        public int stormCooldown = 90;

        @Comment("Prominence Burn: Aura cost")
        public double prominenceAuraCost = 10_000.0;
        @Comment("Prominence Burn: Seconds to charge")
        public int prominenceChargeSeconds = 10;
        @Comment("Prominence Burn: Flame damage")
        public double prominenceDamage = 250.0;
        @Comment("Prominence Burn: Range")
        public double prominenceRange = 60.0;
        @Comment("Prominence Burn: Width of the beam")
        public double prominenceSize = 5.0;
        @Comment("Prominence Burn: Seconds the beam lasts")
        public double prominenceSeconds = 1.5;
        @Comment("Prominence Burn: Seconds Infinite Regeneration is degraded to Ultraspeed Regeneration")
        public int prominenceRegenSeconds = 30;
        @Comment("Prominence Burn: Cooldown in seconds")
        public int prominenceCooldown = 60;
        @Comment("Prominence Burn Plus Ultra: Flame damage")
        public double ultraDamage = 275.0;
        @Comment("Prominence Burn Plus Ultra: Heat damage")
        public double ultraHeatDamage = 275.0;
        @Comment("Prominence Burn Plus Ultra: Radius of the circle of flames")
        public double ultraRadius = 6.0;
        @Comment("Prominence Burn Plus Ultra: Range of the dash")
        public double ultraRange = 16.0;
        @Comment("Prominence Burn Plus Ultra: Dash speed in blocks per second")
        public double ultraSpeed = 40.0;
        @Comment("Prominence Burn Plus Ultra: Blocks the user and target go up")
        public double ultraHeight = 8.0;
        @Comment("Prominence Burn Plus Ultra: % of damage taken away from the user while ascending")
        public double ultraReduction = 0.3;
        @Comment("Prominence Burn Plus Ultra: Cooldown in seconds if the dash misses")
        public int ultraMissCooldown = 5;

        public Hellflame() {
        }
    }

    public static class Frost extends ManasSubConfig {
        @Comment("Skill Mastery Points")
        public double masteryPoints = 5_000.0;

        @Comment("Cold Boost: Cold boost added while toggled on")
        public double coldBoost = 2.0;

        @Comment("Cold Meter: Cold lost each second")
        public double coldLoss = 5.0;
        @Comment("Cold Meter: Seconds without using ice before cold starts dropping")
        public int thawSeconds = 3;
        @Comment("Cold Meter: Cold the user has to drop to before the chill wears off")
        public double chillRecoverCold = 40.0;
        @Comment("Cold Meter: % of movement kept while chilled")
        public double chillMovePercent = 0.8;
        @Comment("Cold Meter: % of attack speed kept while chilled")
        public double chillAttackPercent = 0.8;
        @Comment("Cold Meter: Heat taken from hellflame and blueflame users per ice hit")
        public double heatCooling = 15.0;
        @Comment("Cold Meter: Cold lost per heat gained from hellflame or blueflame")
        public double flameColdReduction = 1.0;

        @Comment("Chill: Seconds of chill given")
        public int chillSeconds = 5;
        @Comment("Chill: Level of chill given")
        public int chillLevel = 1;

        @Comment("Frost Walker: Radius of water frozen")
        public double walkerRadius = 3.0;

        @Comment("Icicle Volley: Aura cost")
        public double volleyAuraCost = 1_500.0;
        @Comment("Icicle Volley: Ice damage per hit")
        public double volleyDamage = 150.0;
        @Comment("Icicle Volley: Icicles fired")
        public int volleyIcicles = 5;
        @Comment("Icicle Volley: Speed in blocks per second")
        public double volleySpeed = 40.0;
        @Comment("Icicle Volley: Cold gained")
        public double volleyCold = 8.0;
        @Comment("Icicle Volley: Cooldown in seconds")
        public int volleyCooldown = 8;

        @Comment("Cryo Arm: Aura cost")
        public double cryoAuraCost = 2_000.0;
        @Comment("Cryo Arm: Ice damage per hit")
        public double cryoDamage = 175.0;
        @Comment("Cryo Arm: Spikes")
        public int cryoSpikes = 3;
        @Comment("Cryo Arm: Spikes with mastery")
        public int cryoSpikesMastered = 6;
        @Comment("Cryo Arm: Range")
        public double cryoRange = 30.0;
        @Comment("Cryo Arm: Cold gained")
        public double cryoCold = 12.0;
        @Comment("Cryo Arm: Cooldown in seconds")
        public int cryoCooldown = 12;

        @Comment("Frostline: Aura cost")
        public double frostlineAuraCost = 2_000.0;
        @Comment("Frostline: Ice damage per hit")
        public double frostlineDamage = 175.0;
        @Comment("Frostline: Range")
        public double frostlineRange = 16.0;
        @Comment("Frostline: Width of the spikes")
        public double frostlineSize = 1.3;
        @Comment("Frostline: Cold gained")
        public double frostlineCold = 10.0;
        @Comment("Frostline: Cooldown in seconds")
        public int frostlineCooldown = 10;

        @Comment("Freeze: Aura cost")
        public double freezeAuraCost = 3_000.0;
        @Comment("Freeze: Seconds the target is frozen")
        public int freezeSeconds = 6;
        @Comment("Freeze: Seconds the target is frozen while Frost Armor is on")
        public int freezeArmorSeconds = 12;
        @Comment("Freeze: Range while Frost Armor is on")
        public double freezeArmorRange = 124.0;
        @Comment("Freeze: Ice damage taken when the glacier is broken")
        public double freezeDamage = 300.0;
        @Comment("Freeze: Health of the glacier")
        public double freezeHealth = 300.0;
        @Comment("Freeze: Cold gained")
        public double freezeCold = 20.0;
        @Comment("Freeze: Cooldown in seconds")
        public int freezeCooldown = 30;

        @Comment("Impale: Aura cost")
        public double impaleAuraCost = 2_500.0;
        @Comment("Impale: Ice damage")
        public double impaleDamage = 200.0;
        @Comment("Impale: Seconds the target is frozen on the spike")
        public int impaleSeconds = 4;
        @Comment("Impale: Cold gained")
        public double impaleCold = 15.0;
        @Comment("Impale: Cooldown in seconds")
        public int impaleCooldown = 20;

        @Comment("Glacier: Aura cost")
        public double glacierAuraCost = 6_000.0;
        @Comment("Glacier: Ice damage")
        public double glacierDamage = 300.0;
        @Comment("Glacier: Range")
        public double glacierRange = 25.0;
        @Comment("Glacier: Range while Frost Armor is on")
        public double glacierArmorRange = 50.0;
        @Comment("Glacier: Width of the glacier")
        public double glacierWidth = 12.0;
        @Comment("Glacier: Height of the glacier")
        public double glacierHeight = 10.0;
        @Comment("Glacier: Speed in blocks per second")
        public double glacierSpeed = 50.0;
        @Comment("Glacier: Seconds the glacier lasts")
        public double glacierSeconds = 6.0;
        @Comment("Glacier: Cold gained")
        public double glacierCold = 35.0;
        @Comment("Glacier: Cooldown in seconds")
        public int glacierCooldown = 90;

        @Comment("Frost Armor: Aura cost")
        public double armorAuraCost = 3_000.0;
        @Comment("Frost Armor: Armor added")
        public double armorBonus = 25.0;
        @Comment("Frost Armor: Cold gained each second")
        public double armorCold = 2.0;
        @Comment("Frost Armor: % of flame damage taken away")
        public double armorFlameReduction = 0.5;
        @Comment("Frost Armor: Cold boost added")
        public double armorColdBoost = 1.0;
        @Comment("Frost Armor: Size multiplier of icicles and spikes")
        public double armorSizeMultiplier = 1.6;
        @Comment("Frost Armor: Cooldown in seconds after taking it off")
        public int armorCooldown = 10;

        public Frost() {
        }
    }

    public static class IcePly extends ManasSubConfig {
        @Comment("Skill Mastery Points")
        public double masteryPoints = 5_000.0;

        @Comment("Ice Range: Range water and ice can be used from")
        public double iceRange = 32.0;
        @Comment("Ice Range: Range water and ice can be used from with mastery")
        public double iceRangeMastered = 64.0;

        @Comment("Ice Boost: Cold boost added")
        public double coldBoost = 1.0;

        @Comment("Ice Shards: Aura cost")
        public double shardsAuraCost = 500.0;
        @Comment("Ice Shards: Shards")
        public int shardsCount = 2;
        @Comment("Ice Shards: Ice damage per shard")
        public double shardsDamage = 25.0;
        @Comment("Ice Shards: Ice damage per shard with mastery")
        public double shardsDamageMastered = 50.0;
        @Comment("Ice Shards: Speed in blocks per second")
        public double shardsSpeed = 40.0;
        @Comment("Ice Shards: Cooldown in seconds")
        public int shardsCooldown = 3;

        @Comment("Ice Spike: Aura cost")
        public double spikeAuraCost = 1_000.0;
        @Comment("Ice Spike: Blocks of water or ice used")
        public int spikeBlocks = 3;
        @Comment("Ice Spike: Range")
        public double spikeRange = 15.0;
        @Comment("Ice Spike: Range with mastery")
        public double spikeRangeMastered = 30.0;
        @Comment("Ice Spike: Ice damage")
        public double spikeDamage = 35.0;
        @Comment("Ice Spike: Ice damage with mastery")
        public double spikeDamageMastered = 70.0;
        @Comment("Ice Spike: Cooldown in seconds")
        public int spikeCooldown = 4;

        @Comment("Ice Platform: Aura cost every second")
        public double platformAuraCost = 100.0;
        @Comment("Ice Platform: Flight speed multiplier")
        public double platformSpeedMultiplier = 1.5;
        @Comment("Ice Platform: Cooldown in seconds")
        public int platformCooldown = 3;

        @Comment("Ice Arena: Aura cost")
        public double arenaAuraCost = 6_000.0;
        @Comment("Ice Arena: Blocks of water or ice used")
        public int arenaBlocks = 16;
        @Comment("Ice Arena: Most water blocks in the arena turned into ice")
        public int arenaWaterBlocks = 256;
        @Comment("Ice Arena: Width of the arena")
        public double arenaSize = 25.0;
        @Comment("Ice Arena: Width of the arena with mastery")
        public double arenaSizeMastered = 50.0;
        @Comment("Ice Arena: Seconds the arena lasts")
        public double arenaSeconds = 60.0;
        @Comment("Ice Arena: Seconds the arena lasts with mastery")
        public double arenaSecondsMastered = 90.0;
        @Comment("Ice Arena: Flame damage before arena melts")
        public double arenaHealth = 600.0;
        @Comment("Ice Arena: % of flame damage reduced inside the arena")
        public double arenaFlameReduction = 0.25;
        @Comment("Ice Arena: % of damage added to moves using the arena's ice")
        public double arenaDamageBonus = 0.25;
        @Comment("Ice Arena: Cold gained each second by Frost users inside the arena")
        public double arenaCold = 3.0;
        @Comment("Ice Arena: Ice damage of the spikes")
        public double arenaDamage = 40.0;
        @Comment("Ice Arena: Cooldown in seconds")
        public int arenaCooldown = 90;

        @Comment("Ice Dragon: Aura cost")
        public double dragonAuraCost = 4_000.0;
        @Comment("Ice Dragon: Largest size in blocks")
        public int dragonMaxSize = 64;
        @Comment("Ice Dragon: Ice damage")
        public double dragonDamage = 150.0;
        @Comment("Ice Dragon: Ice damage with mastery")
        public double dragonDamageMastered = 300.0;
        @Comment("Ice Dragon: Range")
        public double dragonRange = 48.0;
        @Comment("Ice Dragon: Speed in blocks per second")
        public double dragonSpeed = 30.0;
        @Comment("Ice Dragon: Cooldown in seconds")
        public int dragonCooldown = 25;

        public IcePly() {
        }
    }

    public static class FlySwatter extends ManasSubConfig {
        @Comment("Skill Mastery Points")
        public double masteryPoints = 5_000.0;

        @Comment("Increased Reach: Block and entity reach added")
        public double reachBonus = 2.0;
        @Comment("Increased Reach: Block and entity reach added with mastery")
        public double reachBonusMastered = 3.0;

        @Comment("Anti-Air: Damage multiplier against targets in the air")
        public double antiAirMultiplier = 1.25;

        @Comment("Backhand: Aura cost")
        public double backhandAuraCost = 500.0;
        @Comment("Backhand: Damage")
        public double backhandDamage = 30.0;
        @Comment("Backhand: Range")
        public double backhandRange = 16.0;
        @Comment("Backhand: Range with mastery")
        public double backhandRangeMastered = 32.0;
        @Comment("Backhand: Cooldown in seconds")
        public int backhandCooldown = 3;

        @Comment("Sweep: Aura cost")
        public double sweepAuraCost = 1_500.0;
        @Comment("Sweep: % of melee damage dealt")
        public double sweepDamagePercent = 1.15;
        @Comment("Sweep: Range")
        public double sweepRange = 25.0;
        @Comment("Sweep: Reach height above the user")
        public double sweepHeight = 15.0;
        @Comment("Sweep: Cooldown in seconds")
        public int sweepCooldown = 10;

        @Comment("Swat: Aura cost")
        public double swatAuraCost = 1_000.0;
        @Comment("Swat: % of melee damage dealt")
        public double swatDamagePercent = 1.25;
        @Comment("Swat: Range")
        public double swatRange = 16.0;
        @Comment("Swat: Seconds a target in the air stays grounded")
        public int swatGroundedSeconds = 8;
        @Comment("Swat: Cooldown in seconds")
        public int swatCooldown = 8;

        @Comment("Slam: Aura cost")
        public double slamAuraCost = 8_000.0;
        @Comment("Slam: % of melee damage dealt to the target")
        public double slamDamagePercent = 1.25;
        @Comment("Slam: % of melee damage dealt by the shockwave")
        public double slamShockwaveDamagePercent = 0.75;
        @Comment("Slam: Width of the slam")
        public double slamSize = 15.0;
        @Comment("Slam: Width of the slam with mastery")
        public double slamSizeMastered = 30.0;
        @Comment("Slam: Range")
        public double slamRange = 24.0;
        @Comment("Slam: Cooldown in seconds")
        public int slamCooldown = 60;

        public FlySwatter() {
        }
    }

    public static class HeavyPayload extends ManasSubConfig {
        @Comment("Skill Mastery Points")
        public double masteryPoints = 5_000.0;

        @Comment("Payload Amplifier: Elemental boost added")
        public double elementBoost = 1.0;
        @Comment("Payload Amplifier: Wing boost speed multiplier")
        public double wingMultiplier = 2.0;
        @Comment("Payload Amplifier: Fat Absorption fat gained multiplier")
        public double fatMultiplier = 3.0;
        @Comment("Payload Amplifier: Jet boost multiplier")
        public double jetMultiplier = 3.0;
        @Comment("Payload Amplifier: Hellflame damage multiplier")
        public double hellflameDamageMultiplier = 1.15;
        @Comment("Payload Amplifier: Frost Glacier range and size multiplier")
        public double glacierMultiplier = 2.0;
        @Comment("Payload Amplifier: Springlike Limbs passive energy multiplier")
        public double springEnergyMultiplier = 2.0;

        @Comment("Physical Amp: Aura cost")
        public double physicalAuraCost = 200.0;
        @Comment("Physical Amp: Max level")
        public int physicalMaxLevel = 10;
        @Comment("Physical Amp: % of quirk damage added per level")
        public double physicalDamage = 0.025;
        @Comment("Physical Amp: % of quirk damage added per level with mastery")
        public double physicalDamageMastered = 0.05;
        @Comment("Physical Amp: Armor added per level")
        public double physicalArmor = 1.5;
        @Comment("Physical Amp: Armor added per level with mastery")
        public double physicalArmorMastered = 3.0;

        @Comment("Quirk Amp: Aura cost")
        public double quirkAmpAuraCost = 1_000.0;
        @Comment("Quirk Amp: % of damage added to the target's next quirk move")
        public double quirkAmpDamage = 0.15;
        @Comment("Quirk Amp: % of damage added to the target's next quirk move with mastery")
        public double quirkAmpDamageMastered = 0.30;
        @Comment("Quirk Amp: Range")
        public double quirkAmpRange = 16.0;
        @Comment("Quirk Amp: Seconds the amp waits for a quirk move")
        public int quirkAmpSeconds = 60;
        @Comment("Quirk Amp: Seconds the amped move keeps the bonus")
        public int quirkAmpMoveSeconds = 5;
        @Comment("Quirk Amp: Cooldown in seconds")
        public int quirkAmpCooldown = 20;

        public HeavyPayload() {
        }
    }

    public static class AirCannon extends ManasSubConfig {
        @Comment("Skill Mastery Points")
        public double masteryPoints = 2_500.0;

        @Comment("All for One: Damage multiplier from Springlike Limbs")
        public double springlikeDamageMultiplier = 2.0;
        @Comment("All for One: Range multiplier from Springlike Limbs")
        public double springlikeRangeMultiplier = 1.5;
        @Comment("All for One: Damage multiplier from Kinetic Booster")
        public double kineticDamageMultiplier = 2.0;
        @Comment("All for One: Range multiplier from Kinetic Booster")
        public double kineticRangeMultiplier = 1.5;
        @Comment("All for One: Damage multiplier from Heavy Payload")
        public double payloadDamageMultiplier = 2.0;
        @Comment("All for One: Range multiplier from Heavy Payload")
        public double payloadRangeMultiplier = 3.0;

        @Comment("Burst: Aura cost")
        public double burstAuraCost = 500.0;
        @Comment("Burst: Wind damage")
        public double burstDamage = 50.0;
        @Comment("Burst: Range")
        public double burstRange = 12.0;
        @Comment("Burst: Knockback")
        public double burstKnockback = 2.0;
        @Comment("Burst: Cooldown in seconds")
        public int burstCooldown = 4;

        @Comment("Wind Blade: Aura cost")
        public double bladeAuraCost = 800.0;
        @Comment("Wind Blade: Wind damage")
        public double bladeDamage = 75.0;
        @Comment("Wind Blade: Range")
        public double bladeRange = 30.0;
        @Comment("Wind Blade: Speed in blocks per tick")
        public double bladeSpeed = 2.0;
        @Comment("Wind Blade: Size of the blade")
        public double bladeSize = 3.0;
        @Comment("Wind Blade: Knockback")
        public double bladeKnockback = 1.5;
        @Comment("Wind Blade: Cooldown in seconds")
        public int bladeCooldown = 6;

        public AirCannon() {
        }
    }

    public static class AirWalk extends ManasSubConfig {
        @Comment("Skill Mastery Points")
        public double masteryPoints = 2_500.0;

        @Comment("Jump: Extra jumps in the air")
        public int jumpCount = 1;
        @Comment("Jump: Extra jumps in the air with mastery")
        public int jumpCountMastered = 2;

        @Comment("Rise: Aura cost per second")
        public double riseAuraCost = 100.0;
        @Comment("Rise: Blocks risen per second")
        public double riseSpeed = 8.0;
        @Comment("Rise: Cooldown in seconds")
        public int riseCooldown = 0;

        @Comment("Walk: Aura cost")
        public double walkAuraCost = 200.0;
        @Comment("Walk: Aura cost per second while walking on the air")
        public double walkingAuraCost = 50.0;
        @Comment("Walk: Cooldown in seconds")
        public int walkCooldown = 1;

        public AirWalk() {
        }
    }

    public static class QuirkCloning extends ManasSubConfig {
        @Comment("Skill Mastery Points")
        public double masteryPoints = 2_500.0;

        @Comment("Samples: Chance to get a DNA sample when hitting a quirk user with a sword or knife")
        public double sampleChance = 0.1;

        @Comment("Clones: Magicule cost to make a clone")
        public double cloneMagiculeCost = 1_000.0;

        @Comment("Cloned Quirks: Aura and magicule cost multiplier")
        public double clonedCostMultiplier = 1.5;
        @Comment("Cloned Quirks: % of damage taken away")
        public double clonedDamageReduction = 0.15;

        @Comment("All for One: Seconds right click is held to stockpile a clone")
        public double stockpileSeconds = 2.0;

        @Comment("Implant: Seconds the implant takes, -1 uses Harvest Festival time")
        public int implantSeconds = -1;
        @Comment("Implant: Chance to succeed on someone with no quirks")
        public double implantChance = 0.9;
        @Comment("Implant: Chance taken away for each quirk the subject has")
        public double implantChanceReduction = 0.15;
        @Comment("Implant: Lowest chance to succeed")
        public double implantMinChance = 0.05;
        @Comment("Implant: Chance a failed implant turns the subject into a Nomu")
        public double nomuChance = 1.0;
        @Comment("Implant: Chance to succeed on a Nomu")
        public double nomuImplantChance = 1.0;

        public QuirkCloning() {
        }
    }

    public static class Comic extends ManasSubConfig {
        @Comment("Skill Mastery Points")
        public double masteryPoints = 2_500.0;

        @Comment("Throat Damage: Seconds without using Comic before throat starts to recover")
        public int throatRestSeconds = 3;
        @Comment("Throat Damage: Strain recovered per second")
        public double throatLoss = 10.0;
        @Comment("Throat Damage: % of max health lost each second past 50% strain")
        public double throatHealthPercent = 0.01;
        @Comment("Throat Damage: % of max health lost each second past 75% strain")
        public double throatHealthPercentHigh = 0.025;
        @Comment("Throat Damage: % of max health lost each second at 100% strain")
        public double throatHealthPercentFull = 0.05;

        @Comment("Words: Speed in blocks per tick")
        public double wordSpeed = 1.5;
        @Comment("Words: Range")
        public double wordRange = 32.0;

        @Comment("Boing: Aura cost")
        public double boingAuraCost = 200.0;
        @Comment("Boing: % of jump strength added")
        public double boingJumpPercent = 1.0;
        @Comment("Boing: Seconds it lasts on someone else")
        public int boingSeconds = 10;
        @Comment("Boing: Range when used on someone else")
        public double boingRange = 16.0;
        @Comment("Boing: Throat strain added")
        public double boingThroat = 5.0;
        @Comment("Boing: Cooldown in seconds")
        public int boingCooldown = 1;

        @Comment("KA-BOOM!: Aura cost")
        public double kaboomAuraCost = 1_000.0;
        @Comment("KA-BOOM!: Explosion damage")
        public double kaboomDamage = 80.0;
        @Comment("KA-BOOM!: Explosion damage with mastery")
        public double kaboomDamageMastered = 160.0;
        @Comment("KA-BOOM!: Width of the explosion")
        public double kaboomSize = 3.0;
        @Comment("KA-BOOM!: Width of the explosion with mastery")
        public double kaboomSizeMastered = 6.0;
        @Comment("KA-BOOM!: Throat strain added")
        public double kaboomThroat = 20.0;
        @Comment("KA-BOOM!: Cooldown in seconds")
        public int kaboomCooldown = 4;

        @Comment("ZAP: Aura cost")
        public double zapAuraCost = 800.0;
        @Comment("ZAP: Lightning damage")
        public double zapDamage = 35.0;
        @Comment("ZAP: Lightning damage with mastery")
        public double zapDamageMastered = 70.0;
        @Comment("ZAP: Entities the lightning chains on to")
        public int zapChains = 3;
        @Comment("ZAP: Entities the lightning chains on to with mastery")
        public int zapChainsMastered = 6;
        @Comment("ZAP: Lightning damage during a thunderstorm")
        public double zapStormDamage = 70.0;
        @Comment("ZAP: Lightning damage during a thunderstorm with mastery")
        public double zapStormDamageMastered = 140.0;
        @Comment("ZAP: Chains during a thunderstorm")
        public int zapStormChains = 6;
        @Comment("ZAP: Range between chained entities")
        public double zapChainRange = 8.0;
        @Comment("ZAP: Throat strain added")
        public double zapThroat = 15.0;
        @Comment("ZAP: Cooldown in seconds")
        public int zapCooldown = 4;

        @Comment("Zzz: Aura cost")
        public double zzzAuraCost = 600.0;
        @Comment("Zzz: Seconds the target sleeps")
        public int zzzSeconds = 10;
        @Comment("Zzz: Seconds the target sleeps with mastery")
        public int zzzSecondsMastered = 15;
        @Comment("Zzz: Targets with at least this % of the user's EP resist it")
        public double zzzResistPercent = 0.75;
        @Comment("Zzz: Throat strain added")
        public double zzzThroat = 15.0;
        @Comment("Zzz: Cooldown in seconds")
        public int zzzCooldown = 8;

        @Comment("SMOOCH!: Aura cost")
        public double smoochAuraCost = 1_500.0;
        @Comment("SMOOCH!: Seconds the target stays charmed")
        public int smoochSeconds = 30;
        @Comment("SMOOCH!: Seconds the target stays charmed with mastery")
        public int smoochSecondsMastered = 60;
        @Comment("SMOOCH!: Throat strain added")
        public double smoochThroat = 20.0;
        @Comment("SMOOCH!: Cooldown in seconds")
        public int smoochCooldown = 15;

        public Comic() {
        }
    }

    public static class SprayBottle extends ManasSubConfig {
        @Comment("Skill Mastery Points")
        public double masteryPoints = 5_000.0;

        @Comment("Liquid Storage: Most liquid held")
        public double maxLiquid = 1_000.0;
        @Comment("Liquid Storage: Most liquid held with mastery")
        public double maxLiquidMastered = 2_000.0;
        @Comment("Liquid Storage: % of water or poison damage taken that's stored")
        public double storedDamagePercent = 1.0;

        @Comment("Liquid Generation: Liquid gained per second with mastery")
        public double generatedLiquid = 5.0;

        @Comment("Liquid Proficiency: Water, poison, and corrosion boost")
        public double proficiencyBoost = 1.0;

        @Comment("Spray Mixture: % of the damage dealt again as the second liquid")
        public double mixtureDamagePercent = 0.5;

        @Comment("Stream: Aura cost")
        public double streamAuraCost = 300.0;
        @Comment("Stream: Damage")
        public double streamDamage = 30.0;
        @Comment("Stream: Damage with mastery")
        public double streamDamageMastered = 60.0;
        @Comment("Stream: Range")
        public double streamRange = 24.0;
        @Comment("Stream: Liquid used")
        public double streamLiquid = 0.0;
        @Comment("Stream: Cooldown in seconds")
        public int streamCooldown = 1;

        @Comment("Jet: Aura cost")
        public double jetAuraCost = 1_000.0;
        @Comment("Jet: % of max liquid used")
        public double jetLiquidPercent = 0.15;
        @Comment("Jet: Damage for each liquid used")
        public double jetDamagePerLiquid = 2.0;
        @Comment("Jet: Range")
        public double jetRange = 32.0;
        @Comment("Jet: Cooldown in seconds")
        public int jetCooldown = 6;

        @Comment("Mist: Aura cost")
        public double mistAuraCost = 500.0;
        @Comment("Mist: Damage")
        public double mistDamage = 10.0;
        @Comment("Mist: Damage with mastery")
        public double mistDamageMastered = 20.0;
        @Comment("Mist: Width of the mist")
        public double mistSize = 3.0;
        @Comment("Mist: Width of the mist with mastery")
        public double mistSizeMastered = 6.0;
        @Comment("Mist: Range")
        public double mistRange = 12.0;
        @Comment("Mist: Liquid used")
        public double mistLiquid = 0.0;
        @Comment("Mist: Cooldown in seconds")
        public int mistCooldown = 3;

        public SprayBottle() {
        }
    }

    public static class Luminescence extends ManasSubConfig {
        @Comment("Skill Mastery Points")
        public double masteryPoints = 5_000.0;

        @Comment("Afterglow: Seconds a target keeps glowing")
        public int afterglowSeconds = 10;
        @Comment("Afterglow: % more damage glowing targets take from everything")
        public double afterglowDamagePercent = 0.075;
        @Comment("Afterglow: % more damage glowing targets take from everything with mastery")
        public double afterglowDamagePercentMastered = 0.15;

        @Comment("Glow: Light boost")
        public double glowBoost = 1.0;

        @Comment("Light Absorption: Most light held")
        public double maxLight = 1_000.0;
        @Comment("Light Absorption: Light gained per second in the sun")
        public double sunLight = 5.0;
        @Comment("Light Absorption: % of light damage taken that's absorbed as light")
        public double lightDamagePercent = 0.5;
        @Comment("Light Absorption: Light used per second while holding an attack")
        public double heldLight = 5.0;

        @Comment("Flash Burst: Aura cost")
        public double flashAuraCost = 600.0;
        @Comment("Flash Burst: Light damage")
        public double flashDamage = 25.0;
        @Comment("Flash Burst: Light damage with mastery")
        public double flashDamageMastered = 50.0;
        @Comment("Flash Burst: Radius")
        public double flashRadius = 4.0;
        @Comment("Flash Burst: Seconds nearby enemies are blinded")
        public int flashBlindSeconds = 3;
        @Comment("Flash Burst: Cooldown in seconds")
        public int flashCooldown = 3;

        @Comment("Light Lance: Aura cost")
        public double lanceAuraCost = 1_000.0;
        @Comment("Light Lance: Light damage")
        public double lanceDamage = 75.0;
        @Comment("Light Lance: Speed in blocks per tick")
        public double lanceSpeed = 3.0;
        @Comment("Light Lance: Range")
        public double lanceRange = 64.0;
        @Comment("Light Lance: Cooldown in seconds")
        public int lanceCooldown = 4;

        @Comment("Pure Light: Aura cost")
        public double pureAuraCost = 1_500.0;
        @Comment("Pure Light: Aura cost per second while flying")
        public double pureFlyingAuraCost = 200.0;
        @Comment("Pure Light: Speed in blocks per tick")
        public double pureSpeed = 2.5;
        @Comment("Pure Light: Explosion damage when you hit something")
        public double pureDamage = 75.0;
        @Comment("Pure Light: Width of the explosion")
        public double pureSize = 3.0;
        @Comment("Pure Light: Cooldown in seconds")
        public int pureCooldown = 8;

        public Luminescence() {
        }
    }

    public static class Soul extends ManasSubConfig {
        @Comment("Skill Mastery Points")
        public double masteryPoints = 2_500.0;

        @Comment("Pino: % of the user's max HP Pino has")
        public double pinoHealthPercent = 1.0 / 15.0;
        @Comment("Pino: Seconds before Pino revives")
        public int reviveSeconds = 15;
        @Comment("Pino: Flight speed in blocks per second")
        public double pinoSpeed = 14.0;
        @Comment("Pino: Color test")
        public int pinoColor = 3;

        @Comment("Courier: Range Pino picks up items in")
        public double courierRange = 16.0;

        @Comment("Soul Boost: Max soul HP multiplier")
        public double soulHealthMultiplier = 2.0;
        @Comment("Soul Boost: Soul HP regeneration multiplier")
        public double soulRegenMultiplier = 2.0;

        @Comment("Decoy: Range")
        public double decoyRange = 32.0;
        @Comment("Decoy: Seconds Pino draws aggro")
        public int decoySeconds = 20;
        @Comment("Decoy: Range mobs are aggroed from")
        public double decoyRadius = 32.0;
        @Comment("Decoy: Cooldown in seconds")
        public int decoyCooldown = 10;

        @Comment("Support Mode: Range")
        public double supportRange = 32.0;
        @Comment("Support Mode: Boost added to every element")
        public double supportBoost = 0.25;
        @Comment("Support Mode: Boost added to every element with mastery")
        public double supportBoostMastered = 0.5;
        @Comment("Support Mode: Cooldown in seconds")
        public int supportCooldown = 5;

        @Comment("Scout Mode: Range")
        public double scoutRange = 48.0;
        @Comment("Scout Mode: Radius Pino finds concealed targets in")
        public double scoutRadius = 24.0;
        @Comment("Scout Mode: Presence concealment Pino can see through")
        public double scoutConcealment = 2.0;
        @Comment("Scout Mode: Presence concealment Pino can see through with mastery")
        public double scoutConcealmentMastered = 3.0;
        @Comment("Scout Mode: Seconds Pino scouts for")
        public int scoutSeconds = 60;
        @Comment("Scout Mode: Range Pino can be flown from the user")
        public double controlRange = 96.0;
        @Comment("Scout Mode: Cooldown in seconds")
        public int scoutCooldown = 5;

        @Comment("Recovery Mode: Range")
        public double recoveryRange = 32.0;
        @Comment("Recovery Mode: Seconds Pino heals for")
        public int recoverySeconds = 20;
        @Comment("Recovery Mode: Seconds before Pino revives if he dies")
        public int recoveryReviveSeconds = 60;
        @Comment("Recovery Mode: Cooldown in seconds")
        public int recoveryCooldown = 45;

        public Soul() {
        }
    }

    public static class PlusUltra extends ManasSubConfig {
        @Comment("Skill Mastery Points")
        public double masteryPoints = 500.0;
        @Comment("Aura Acquirement Cost")
        public double auraAcquirement = 1_000.0;

        @Comment("Go Beyond: % of meter gained each hit dealt")
        public double hitGain = 0.1;
        @Comment("Go Beyond: % of meter gained each hit taken")
        public double hurtGain = 0.1;

        @Comment("Plus Ultra: % of meter needed to activate")
        public double activationMeter = 10.0;
        @Comment("Plus Ultra: % of meter drained each second")
        public double drainPerSecond = 1.0;
        @Comment("Plus Ultra: % of max HP healed at 10% - 100% meter")
        public List<Double> healPercents = List.of(0.2, 0.25, 0.3, 0.4, 0.5, 0.6, 0.7, 0.8, 0.9, 1.0);
        @Comment("Plus Ultra: % of max soul HP healed at 10% - 100% meter")
        public List<Double> soulHealPercents = List.of(0.0, 0.0, 0.1, 0.4, 0.5, 0.6, 0.7, 0.8, 0.9, 1.0);
        @Comment("Plus Ultra: % of damage added to quirk attacks at 10% - 100% meter")
        public List<Double> damagePercents = List.of(0.1, 0.2, 0.3, 0.4, 0.5, 0.6, 0.7, 0.8, 0.9, 1.0);
        @Comment("Plus Ultra: % of max HP given as barrier points at 10% - 100% meter")
        public List<Double> barrierPercents = List.of(0.0, 0.0, 0.0, 0.0, 0.5, 0.6, 0.7, 0.8, 0.9, 2.0);

        public PlusUltra() {
        }
    }
}
