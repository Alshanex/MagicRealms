package net.alshanex.magic_realms;

import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.fml.event.config.ModConfigEvent;
import net.neoforged.neoforge.common.ModConfigSpec;

import java.util.Arrays;
import java.util.List;
import java.util.stream.Collectors;

// An example config class. This is not required, but it's a good idea to have one to keep your config organized.
// Demonstrates how to use Neo's config APIs
@EventBusSubscriber(modid = MagicRealms.MODID, bus = EventBusSubscriber.Bus.MOD)
public class Config
{
    private static final ModConfigSpec.Builder BUILDER = new ModConfigSpec.Builder();

    private static final ModConfigSpec.IntValue MAX_CONTRACTED_MERCENARIES = BUILDER
            .comment("Max number of mercenaries a single player can have under contract at once (all dimensions combined). 0 = no limit.")
            .defineInRange("maxContractedMercenaries", 0, 0, Integer.MAX_VALUE);

    private static final ModConfigSpec.IntValue IMMORTAL_STUN_DURATION = BUILDER
            .comment("Duration in seconds that immortal entities are stunned after being knocked out")
            .defineInRange("immortalStunDuration", 10, 1, 60);

    private static final ModConfigSpec.DoubleValue CUSTOM_TEXTURE_CHANCE = BUILDER
            .comment("Chance of a human spawning with one of the textures from the additional textures directory (0.5 = 50%)")
            .defineInRange("customTextureChance", 0.1, 0, 1.0);

    private static final ModConfigSpec.IntValue MINUTES_UNTIL_PERMANENT = BUILDER
            .comment("Duration in minutes needed to be able to establish a permanent contract with a human")
            .defineInRange("minutesUntilPermanent", 200, 1, Integer.MAX_VALUE);

    private static final ModConfigSpec.IntValue MINUTES_PER_CONTRACT = BUILDER
            .comment("Duration in minutes contracts will last for")
            .defineInRange("minutesPerContract", 10, 1, Integer.MAX_VALUE);

    private static final ModConfigSpec.IntValue MAX_MERCENARIES_IN_RADIUS = BUILDER
            .comment("Max amount of mercenaries that can spawn in chairs inside a 20 blocks radius.")
            .defineInRange("maxMercenariesInRadius", 8, 1, Integer.MAX_VALUE);

    private static final ModConfigSpec.BooleanValue ATTEMPT_USE_UNCLASSIFIED_SPELLS = BUILDER
            .comment("If mercenaries should attempt to use unclassified spells (set at your own risk).")
            .define("attemptCastUnclassifiedSpells", false);

    // Marcus Boss Stats (mirrors Iron's Spells Tyros config: negative values nerf, positive values buff)
    private static final ModConfigSpec.DoubleValue MARCUS_ADDITIONAL_HEALTH = BUILDER
            .comment("Additional Health for Marcus Thorpan (can be negative to nerf)")
            .defineInRange("marcus.additionalHealth", 0.0, -400.0, 10000.0);

    private static final ModConfigSpec.DoubleValue MARCUS_ADDITIONAL_SPELL_POWER = BUILDER
            .comment("Additional Spell Power for Marcus Thorpan (additive percent, e.g. 0.5 = +50%, -0.25 = -25%)")
            .defineInRange("marcus.additionalSpellPower", 0.0, -0.9, 10.0);

    // Name configuration section
    private static final ModConfigSpec.ConfigValue<List<? extends String>> MALE_NAMES = BUILDER
            .comment("List of male names for human entities")
            .defineList("maleNames", getDefaultMaleNames(), obj -> obj instanceof String);

    private static final ModConfigSpec.ConfigValue<List<? extends String>> FEMALE_NAMES = BUILDER
            .comment("List of female names for human entities")
            .defineList("femaleNames", getDefaultFemaleNames(), obj -> obj instanceof String);

    static final ModConfigSpec SPEC = BUILDER.build();

    public static int immortalStunDuration;
    public static double customTextureChance;
    public static int minutesUntilPermanent;
    public static int minutesPerContract;
    public static int maxMercenariesInRadius;
    public static boolean attemptCastUnclassifiedSpells;
    public static int maxContractedMercenaries;
    public static double marcusAdditionalHealth;
    public static double marcusAdditionalSpellPower;

    // Name lists
    public static List<String> maleNames;
    public static List<String> femaleNames;

    @SubscribeEvent
    static void onLoad(final ModConfigEvent event)
    {
        immortalStunDuration = IMMORTAL_STUN_DURATION.get();
        customTextureChance = CUSTOM_TEXTURE_CHANCE.get();
        minutesUntilPermanent = MINUTES_UNTIL_PERMANENT.get();
        minutesPerContract = MINUTES_PER_CONTRACT.get();
        maxMercenariesInRadius = MAX_MERCENARIES_IN_RADIUS.get();
        attemptCastUnclassifiedSpells = ATTEMPT_USE_UNCLASSIFIED_SPELLS.get();
        maxContractedMercenaries = MAX_CONTRACTED_MERCENARIES.get();
        marcusAdditionalHealth = MARCUS_ADDITIONAL_HEALTH.get();
        marcusAdditionalSpellPower = MARCUS_ADDITIONAL_SPELL_POWER.get();

        maleNames = MALE_NAMES.get().stream().map(String::valueOf).collect(Collectors.toList());
        femaleNames = FEMALE_NAMES.get().stream().map(String::valueOf).collect(Collectors.toList());
    }

    private static List<String> getDefaultMaleNames() {
        return Arrays.asList(
                "Aldric", "Bowen", "Cedric", "Dorian", "Edmund", "Felix", "Gareth", "Hugo",
                "Ivan", "Jasper", "Klaus", "Leon", "Magnus", "Nolan", "Oscar", "Preston",
                "Quentin", "Roland", "Sebastian", "Tristan", "Ulric", "Victor", "Winston",
                "Aaron", "Abdul", "Abraham", "Adam", "Adrian", "Ahmed", "Akira", "Alan", "Albert", "Alexander",
                "Ali", "Amir", "Andre", "Andrew", "Angelo", "Antonio", "Ari", "Arthur", "Arjun", "Asher",
                "Ashton", "Axel", "Benjamin", "Blake", "Boris", "Brandon", "Brian", "Bruno", "Caleb", "Carlos",
                "Cedric", "Chen", "Christian", "Christopher", "Connor", "Daniel", "David", "Diego", "Dmitri", "Dylan",
                "Edgar", "Eduardo", "Edward", "Elias", "Emmanuel", "Erik", "Ethan", "Felix", "Fernando", "Francisco",
                "Gabriel", "George", "Giovanni", "Gonzalo", "Gustav", "Hassan", "Henry", "Hugo", "Ian", "Ibrahim",
                "Isaac", "Ivan", "Jack", "Jacob", "James", "Jason", "Javier", "Jean", "Jesus", "John",
                "Jonathan", "Jorge", "Jose", "Joseph", "Joshua", "Juan", "Julian", "Justin", "Kai", "Kevin",
                "Klaus", "Leonardo", "Liam", "Louis", "Lucas", "Luis", "Marco", "Marcus", "Mario", "Mark",
                "Martin", "Matthew", "Max", "Michael", "Miguel", "Nathan", "Nicholas", "Noah", "Oliver", "Omar",
                "Oscar", "Pablo", "Patrick", "Paul", "Pedro", "Peter", "Rafael", "Ramon", "Ricardo", "Richard",
                "Robert", "Roberto", "Ryan", "Samuel", "Santiago", "Sebastian", "Sergio", "Simon", "Stefan", "Stephen",
                "Thomas", "Timothy", "Victor", "Vincent", "William", "Xavier", "Zachary"
        );
    }

    private static List<String> getDefaultFemaleNames() {
        return Arrays.asList(
                "Aria", "Beatrice", "Celeste", "Diana", "Evelyn", "Fiona", "Grace", "Helena",
                "Isabella", "Jasmine", "Katherine", "Luna", "Morgana", "Natalie", "Ophelia",
                "Penelope", "Quinn", "Rose", "Seraphina", "Tessa", "Ursula", "Victoria",
                "Aaliyah", "Abigail", "Ada", "Adriana", "Aisha", "Alana", "Alexandra", "Alice", "Alicia", "Amanda",
                "Amelia", "Amy", "Ana", "Andrea", "Angela", "Anna", "Anne", "Aria", "Ariana", "Ashley",
                "Aurora", "Ava", "Beatrice", "Bella", "Beth", "Bianca", "Brooke", "Camila", "Carla", "Carmen",
                "Caroline", "Catherine", "Celia", "Charlotte", "Chloe", "Christina", "Clara", "Claudia", "Danielle", "Diana",
                "Elena", "Elizabeth", "Emily", "Emma", "Eva", "Faith", "Fatima", "Felicia", "Fiona", "Gabriela",
                "Grace", "Hannah", "Helen", "Isabella", "Jasmine", "Jennifer", "Jessica", "Julia", "Katherine", "Laura",
                "Leah", "Linda", "Lisa", "Luna", "Madison", "Maria", "Michelle", "Natalie", "Nicole", "Olivia",
                "Patricia", "Rachel", "Rebecca", "Rose", "Ruth", "Samantha", "Sarah", "Sofia", "Sophia", "Stephanie",
                "Susan", "Taylor", "Teresa", "Victoria", "Zoe"
        );
    }
}