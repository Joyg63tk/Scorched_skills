package net.scorchedskills.player;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.player.Player;
import net.scorchedskills.SkillsConfig;
import net.scorchedskills.skill.SkillEffect;
import net.scorchedskills.skill.SkillNode;
import net.scorchedskills.skill.SkillTree;
import net.scorchedskills.skill.SkillTrees;

import io.netty.buffer.ByteBuf;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * A player's skill level and allocated ranks. Ranks are keyed "tree_id#node_id".
 * Points are tracked as earned and spent so a reset refunds exactly what was paid.
 */
public class PlayerSkills {
    /** The six class trees from before the specializations. Points still in them are handed back. */
    private static final Set<String> REMOVED_TREES = Set.of("scorched_skills:gunslinger", "scorched_skills:breacher",
            "scorched_skills:marksman", "scorched_skills:commando", "scorched_skills:demolitionist", "scorched_skills:technician");

    public static final Codec<PlayerSkills> CODEC = RecordCodecBuilder.create(i -> i.group(
            Codec.INT.optionalFieldOf("level", 1).forGetter(s -> s.level),
            Codec.INT.optionalFieldOf("xp", 0).forGetter(s -> s.xp),
            Codec.INT.optionalFieldOf("earned", -1).forGetter(s -> s.earnedPoints),
            Codec.INT.optionalFieldOf("spent", 0).forGetter(s -> s.spentPoints),
            Codec.unboundedMap(Codec.STRING, Codec.INT).optionalFieldOf("ranks", Map.of()).forGetter(s -> s.ranks)
    ).apply(i, PlayerSkills::new));

    public static final StreamCodec<ByteBuf, PlayerSkills> STREAM_CODEC = ByteBufCodecs.fromCodec(CODEC);

    private int level;
    private int xp;
    /** -1 until the first time the server sees this player, then starting points are granted. */
    private int earnedPoints;
    private int spentPoints;
    private final Map<String, Integer> ranks;

    public PlayerSkills() {
        this(1, 0, -1, 0, Map.of());
    }

    private PlayerSkills(int level, int xp, int earned, int spent, Map<String, Integer> ranks) {
        this.level = level;
        this.xp = xp;
        this.earnedPoints = earned;
        this.spentPoints = spent;
        this.ranks = new HashMap<>(ranks);
    }

    public static String key(ResourceLocation tree, String node) {
        return tree + "#" + node;
    }

    public int level() { return level; }
    public int xp() { return xp; }
    public int earnedPoints() { return Math.max(0, earnedPoints); }
    public int spentPoints() { return spentPoints; }
    public int unspentPoints() { return Math.max(0, earnedPoints() - spentPoints); }
    public Map<String, Integer> ranks() { return ranks; }

    public void ensureInitialized() {
        if (earnedPoints < 0) earnedPoints = SkillsConfig.STARTING_POINTS.get();
    }

    /** Refunds everything if this save has ranks in a class tree that no longer exists. */
    public boolean refundRemovedTrees(SkillTrees trees) {
        for (String key : ranks.keySet()) {
            String tree = key.substring(0, Math.max(0, key.indexOf('#')));
            if (REMOVED_TREES.contains(tree) && trees.get(ResourceLocation.tryParse(tree)) == null) {
                reset();
                return true;
            }
        }
        return false;
    }

    public int rank(ResourceLocation tree, String node) {
        return ranks.getOrDefault(key(tree, node), 0);
    }

    public int pointsInTree(SkillTree tree) {
        int total = 0;
        for (SkillNode node : tree.nodes().values()) total += rank(tree.id(), node.id()) * node.cost();
        return total;
    }

    public void addPoints(int amount) {
        ensureInitialized();
        earnedPoints = Math.max(0, earnedPoints + amount);
    }

    public static int xpToNext(int level) {
        return SkillsConfig.XP_BASE.get() + SkillsConfig.XP_PER_LEVEL.get() * (level - 1);
    }

    /** Adds skill XP, levelling up as needed. Returns the number of levels gained. */
    public int addXp(int amount) {
        ensureInitialized();
        int maxLevel = SkillsConfig.MAX_LEVEL.get();
        if (level >= maxLevel || amount <= 0) return 0;
        xp += amount;
        int gained = 0;
        while (level < maxLevel && xp >= xpToNext(level)) {
            xp -= xpToNext(level);
            level++;
            gained++;
            earnedPoints += SkillsConfig.POINTS_PER_LEVEL.get();
        }
        if (level >= maxLevel) xp = 0;
        return gained;
    }

    public enum AllocateResult { OK, MAX_RANK, NOT_ENOUGH_POINTS, MISSING_REQUIREMENT, NEEDS_TREE_POINTS, UNKNOWN }

    public AllocateResult canAllocate(SkillTree tree, SkillNode node) {
        if (tree == null || node == null) return AllocateResult.UNKNOWN;
        if (rank(tree.id(), node.id()) >= node.maxRank()) return AllocateResult.MAX_RANK;
        if (!requirementMet(tree, node)) return AllocateResult.MISSING_REQUIREMENT;
        if (pointsInTree(tree) < node.treePoints()) return AllocateResult.NEEDS_TREE_POINTS;
        if (unspentPoints() < node.cost()) return AllocateResult.NOT_ENOUGH_POINTS;
        return AllocateResult.OK;
    }

    /** Any one of the nodes with arrows into this one at max rank (true if there are none). */
    public boolean requirementMet(SkillTree tree, SkillNode node) {
        if (node.requires().isEmpty()) return true;
        for (String req : node.requires()) {
            SkillNode parent = tree.node(req);
            if (parent != null && rank(tree.id(), req) >= parent.maxRank()) return true;
        }
        return false;
    }

    public AllocateResult allocate(SkillTree tree, SkillNode node) {
        AllocateResult r = canAllocate(tree, node);
        if (r != AllocateResult.OK) return r;
        spentPoints += node.cost();
        ranks.merge(key(tree.id(), node.id()), 1, Integer::sum);
        return r;
    }

    public void reset() {
        ranks.clear();
        spentPoints = 0;
    }

    public void copyFrom(PlayerSkills other) {
        this.level = other.level;
        this.xp = other.xp;
        this.earnedPoints = other.earnedPoints;
        this.spentPoints = other.spentPoints;
        this.ranks.clear();
        this.ranks.putAll(other.ranks);
    }

    /** An effect together with the rank it applies at. */
    public record ActiveEffect(SkillEffect effect, int rank) {}

    /** Every effect this player has, from all allocated nodes. */
    public List<ActiveEffect> activeEffects(SkillTrees trees) {
        List<ActiveEffect> out = new ArrayList<>();
        for (SkillTree tree : trees.all()) {
            for (SkillNode node : tree.nodes().values()) {
                int r = rank(tree.id(), node.id());
                if (r > 0) for (SkillEffect e : node.effects()) out.add(new ActiveEffect(e, r));
            }
        }
        return out;
    }

    public static PlayerSkills get(Player player) {
        return player.getData(ModAttachments.SKILLS);
    }
}
