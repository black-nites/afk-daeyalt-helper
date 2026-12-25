package com.sketti.afkdaeyalthelper;

import com.google.inject.Provides;
import java.util.HashSet;
import java.util.Set;
import javax.inject.Inject;
import net.runelite.api.Client;
import net.runelite.api.GameObject;
import net.runelite.api.GameState;
import net.runelite.api.Player;
import net.runelite.api.Skill;
import net.runelite.api.Tile;
import net.runelite.api.WorldView;
import net.runelite.api.coords.WorldPoint;
import net.runelite.api.gameval.AnimationID;
import net.runelite.api.events.GameObjectDespawned;
import net.runelite.api.events.GameObjectSpawned;
import net.runelite.api.events.GameStateChanged;
import net.runelite.api.events.GameTick;
import net.runelite.api.events.MenuOptionClicked;
import net.runelite.api.events.StatChanged;
import net.runelite.client.config.ConfigManager;
import net.runelite.client.eventbus.Subscribe;
import net.runelite.client.plugins.Plugin;
import net.runelite.client.plugins.PluginDescriptor;
import net.runelite.client.ui.overlay.OverlayManager;

/**
 * AFK helper for daeyalt essence mining (Darkmeyer basement, 3 rocks, only one active at a
 * time). Blacks out the screen while you're mining; pauses (dim off) the instant you click
 * something other than the active rock, the rock you're on actually moves, or you simply stop
 * performing the mining animation (and gaining XP) for several seconds without any of those --
 * e.g. equipping an item from the inventory. Dim only comes back on once a real Mining XP gain
 * confirms you're mining again -- a fresh click alone doesn't resume it.
 *
 * The active rock spawns fresh (object id 39095) wherever it's currently active, and stays
 * for a guaranteed 92 ticks before it can move at any tick up to tick 110.
 */
@PluginDescriptor(
	name = "AFK Daeyalt Helper",
	description = "Blacks out the screen while mining daeyalt essence, pauses on click-away or the rock moving",
	tags = {"afk", "mining", "daeyalt", "darkmeyer", "morytania", "overlay", "timer"}
)
public class AfkDaeyaltHelperPlugin extends Plugin
{
	private static final int ACTIVE_ID = 39095; // DAEYALT_STONE_TOP_ACTIVE
	private static final Set<Integer> ROCK_IDS = new HashSet<>();
	static
	{
		ROCK_IDS.add(39094); // DAEYALT_STONE_TOP
		ROCK_IDS.add(ACTIVE_ID);
		ROCK_IDS.add(39096); // DAEYALT_STONE_BASE
		ROCK_IDS.add(39097); // DAEYALT_STONE_MID
	}

	private static final String MINE_OPTION = "Mine";
	private static final double TICK_SECONDS = 0.6;
	static final int MAX_MOVE_TICK = 110; // guaranteed to have moved by this tick (guaranteed active for the first 92)

	private static final int ARRIVE_RADIUS = 2;
	private static final int DEPART_RADIUS = 8;
	private static final int MAX_TRAVEL_TICKS = 50; // ~30s grace to walk to a clicked-but-distant rock

	// Clicking a different object/NPC and the tile actually going inactive are both covered above,
	// but neither one catches "stopped mining without doing anything that counts as a click-away" --
	// e.g. equipping an item from the inventory interrupts the mining animation without touching the
	// world or the tracked tile. No real mining animation (and no XP) for this long is the generic
	// backstop for that whole class of case.
	private static final int NO_ACTIVITY_TICKS = 12; // ~7.2s

	/**
	 * Every "HUMAN_MINING_*PICKAXE*" animation id AnimationID.gameval defines (pickaxe tier,
	 * cosmetic variant, wall-mining pose, etc.), listed explicitly as a plain list rather than
	 * discovered at runtime, since plugin-hub plugins must not inspect classes dynamically.
	 */
	private static final Set<Integer> MINING_ANIMATION_IDS = Set.of(
		AnimationID.HUMAN_MINING_DRAGON_PICKAXE_PRETTY_WALL, AnimationID.HUMAN_MINING_RUNE_PICKAXE, AnimationID.HUMAN_MINING_BRONZE_PICKAXE,
		AnimationID.HUMAN_MINING_IRON_PICKAXE, AnimationID.HUMAN_MINING_STEEL_PICKAXE, AnimationID.HUMAN_MINING_ADAMANT_PICKAXE,
		AnimationID.HUMAN_MINING_MITHRIL_PICKAXE, AnimationID.HUMAN_MINING_DRAGON_PICKAXE_PRETTY, AnimationID.HUMAN_MINING_DRAGON_PICKAXE_PRETTY_NOREACHFORWARD,
		AnimationID.HUMAN_MINING_BLACK_PICKAXE_WALL, AnimationID.HUMAN_MINING_BLACK_PICKAXE, AnimationID.HUMAN_MINING_INFERNAL_PICKAXE_WALL,
		AnimationID.HUMAN_MINING_INFERNAL_PICKAXE, AnimationID.HUMAN_MINING_INFERNAL_PICKAXE_NOREACHFORWARD, AnimationID.HUMAN_MINING_BLACK_PICKAXE_NOREACHFORWARD,
		AnimationID.HUMAN_MINING_RUNE_PICKAXE_NOREACHFORWARD, AnimationID.HUMAN_MINING_BRONZE_PICKAXE_NOREACHFORWARD, AnimationID.HUMAN_MINING_IRON_PICKAXE_NOREACHFORWARD,
		AnimationID.HUMAN_MINING_STEEL_PICKAXE_NOREACHFORWARD, AnimationID.HUMAN_MINING_ADAMANT_PICKAXE_NOREACHFORWARD, AnimationID.HUMAN_MINING_MITHRIL_PICKAXE_NOREACHFORWARD,
		AnimationID.HUMAN_MINING_RUNE_PICKAXE_WALL, AnimationID.HUMAN_MINING_BRONZE_PICKAXE_WALL, AnimationID.HUMAN_MINING_IRON_PICKAXE_WALL,
		AnimationID.HUMAN_MINING_STEEL_PICKAXE_WALL, AnimationID.HUMAN_MINING_ADAMANT_PICKAXE_WALL, AnimationID.HUMAN_MINING_MITHRIL_PICKAXE_WALL,
		AnimationID.HUMAN_MINING_DRAGON_PICKAXE_WALL, AnimationID.HUMAN_MINING_DRAGON_PICKAXE, AnimationID.HUMAN_MINING_DRAGON_PICKAXE_NOREACHFORWARD,
		AnimationID.HUMAN_MINING_3A_PICKAXE_WALL, AnimationID.HUMAN_MINING_3A_PICKAXE, AnimationID.HUMAN_MINING_3A_PICKAXE_NOREACHFORWARD,
		AnimationID.HUMAN_MINING_GILDED_PICKAXE_WALL, AnimationID.HUMAN_MINING_GILDED_PICKAXE, AnimationID.HUMAN_MINING_GILDED_PICKAXE_NOREACHFORWARD,
		AnimationID.HUMAN_MINING_ZALCANO_PICKAXE_WALL, AnimationID.HUMAN_MINING_CRYSTAL_PICKAXE_WALL, AnimationID.HUMAN_MINING_ZALCANO_PICKAXE,
		AnimationID.HUMAN_MINING_CRYSTAL_PICKAXE, AnimationID.HUMAN_MINING_GAUNTLET_PICKAXE_HM, AnimationID.HUMAN_MINING_ZALCANO_PICKAXE_NOREACHFORWARD,
		AnimationID.HUMAN_MINING_CRYSTAL_PICKAXE_NOREACHFORWARD, AnimationID.HUMAN_MINING_ZALCANO_BRONZE_PICKAXE, AnimationID.HUMAN_MINING_ZALCANO_IRON_PICKAXE,
		AnimationID.HUMAN_MINING_ZALCANO_BLACK_PICKAXE, AnimationID.HUMAN_MINING_ZALCANO_STEEL_PICKAXE, AnimationID.HUMAN_MINING_ZALCANO_MITHRIL_PICKAXE,
		AnimationID.HUMAN_MINING_ZALCANO_ADAMANT_PICKAXE, AnimationID.HUMAN_MINING_ZALCANO_RUNE_PICKAXE, AnimationID.HUMAN_MINING_ZALCANO_GILDED_PICKAXE,
		AnimationID.HUMAN_MINING_ZALCANO_DRAGON_PICKAXE, AnimationID.HUMAN_MINING_ZALCANO_DRAGON_PICKAXE_PRETTY, AnimationID.HUMAN_MINING_ZALCANO_ZALCANO_PICKAXE,
		AnimationID.HUMAN_MINING_ZALCANO_INFERNAL_PICKAXE, AnimationID.HUMAN_MINING_ZALCANO_3A_PICKAXE, AnimationID.HUMAN_MINING_ZALCANO_CRYSTAL_PICKAXE,
		AnimationID.HUMAN_MINING_LEAGUE_TRAILBLAZER_PICKAXE_WALL, AnimationID.HUMAN_MINING_LEAGUE_TRAILBLAZER_PICKAXE, AnimationID.HUMAN_MINING_LEAGUE_TRAILBLAZER_PICKAXE_NOREACHFORWARD,
		AnimationID.HUMAN_MINING_ZALCANO_LEAGUE_TRAILBLAZER_PICKAXE, AnimationID.HUMAN_MINING_TRAILBLAZER_PICKAXE_NO_INFERNAL_WALL, AnimationID.HUMAN_MINING_TRAILBLAZER_PICKAXE_NO_INFERNAL,
		AnimationID.HUMAN_MINING_TRAILBLAZER_PICKAXE_NO_INFERNAL_NOREACHFORWARD, AnimationID.HUMAN_MINING_ZALCANO_TRAILBLAZER_PICKAXE_NO_INFERNAL, AnimationID.HUMAN_MINING_HET_BRONZE_PICKAXE,
		AnimationID.HUMAN_MINING_HET_IRON_PICKAXE, AnimationID.HUMAN_MINING_HET_BLACK_PICKAXE, AnimationID.HUMAN_MINING_HET_STEEL_PICKAXE,
		AnimationID.HUMAN_MINING_HET_MITHRIL_PICKAXE, AnimationID.HUMAN_MINING_HET_ADAMANT_PICKAXE, AnimationID.HUMAN_MINING_HET_RUNE_PICKAXE,
		AnimationID.HUMAN_MINING_HET_GILDED_PICKAXE, AnimationID.HUMAN_MINING_HET_DRAGON_PICKAXE, AnimationID.HUMAN_MINING_HET_DRAGON_PICKAXE_PRETTY,
		AnimationID.HUMAN_MINING_HET_ZALCANO_PICKAXE, AnimationID.HUMAN_MINING_HET_INFERNAL_PICKAXE, AnimationID.HUMAN_MINING_HET_3A_PICKAXE,
		AnimationID.HUMAN_MINING_HET_CRYSTAL_PICKAXE, AnimationID.HUMAN_MINING_HET_LEAGUE_TRAILBLAZER_PICKAXE, AnimationID.HUMAN_MINING_HET_TRAILBLAZER_PICKAXE_NO_INFERNAL,
		AnimationID.HUMAN_MINING_TRAILBLAZER_PICKAXE_WALL, AnimationID.HUMAN_MINING_TRAILBLAZER_RELOADED_PICKAXE_WALL, AnimationID.HUMAN_MINING_TRAILBLAZER_RELOADED_PICKAXE_NO_INFERNAL_WALL,
		AnimationID.HUMAN_MINING_TRAILBLAZER_PICKAXE, AnimationID.HUMAN_MINING_TRAILBLAZER_RELOADED_PICKAXE, AnimationID.HUMAN_MINING_TRAILBLAZER_RELOADED_PICKAXE_NO_INFERNAL,
		AnimationID.HUMAN_MINING_HET_TRAILBLAZER_PICKAXE, AnimationID.HUMAN_MINING_HET_TRAILBLAZER_RELOADED_PICKAXE, AnimationID.HUMAN_MINING_HET_TRAILBLAZER_RELOADED_PICKAXE_NO_INFERNAL,
		AnimationID.HUMAN_MINING_TRAILBLAZER_PICKAXE_NOREACHFORWARD, AnimationID.HUMAN_MINING_TRAILBLAZER_RELOADED_PICKAXE_NOREACHFORWARD, AnimationID.HUMAN_MINING_TRAILBLAZER_RELOADED_PICKAXE_NO_INFERNAL_NOREACHFORWARD,
		AnimationID.HUMAN_MINING_ZALCANO_TRAILBLAZER_PICKAXE, AnimationID.HUMAN_MINING_ZALCANO_TRAILBLAZER_RELOADED_PICKAXE, AnimationID.HUMAN_MINING_ZALCANO_TRAILBLAZER_RELOADED_PICKAXE_NO_INFERNAL
	);

	enum State
	{
		IDLE,
		MINING,
		PAUSED
	}

	@Inject
	private Client client;

	@Inject
	private AfkDaeyaltHelperConfig config;

	@Inject
	private OverlayManager overlayManager;

	@Inject
	private AfkDaeyaltHelperOverlay overlay;

	private State state = State.IDLE;
	private WorldPoint trackedLocation;
	private int activationTicksElapsed;
	private int ticksSincePaused;
	private int lastMiningXp = -1;
	private boolean hasArrived;
	private int ticksSinceActivity;

	// Ground truth for the rock's own cycle, independent of the player's mining state.
	private GameObject activeRock;
	private int activeRockSpawnTick = -1;

	@Provides
	AfkDaeyaltHelperConfig provideConfig(ConfigManager configManager)
	{
		return configManager.getConfig(AfkDaeyaltHelperConfig.class);
	}

	@Override
	protected void startUp()
	{
		overlayManager.add(overlay);
		reset();
	}

	@Override
	protected void shutDown()
	{
		overlayManager.remove(overlay);
		reset();
	}

	@Subscribe
	public void onGameStateChanged(GameStateChanged event)
	{
		if (event.getGameState() != GameState.LOGGED_IN)
		{
			reset();
			activeRock = null;
			activeRockSpawnTick = -1;
		}
	}

	@Subscribe
	public void onGameObjectSpawned(GameObjectSpawned event)
	{
		if (event.getGameObject().getId() == ACTIVE_ID)
		{
			activeRock = event.getGameObject();
			activeRockSpawnTick = client.getTickCount();
		}
	}

	@Subscribe
	public void onGameObjectDespawned(GameObjectDespawned event)
	{
		// Only used for the display estimate's spawn-tick bookkeeping now -- the actual pause
		// trigger is the per-tick tile check below, which can't miss regardless of event order.
		if (activeRock == event.getGameObject())
		{
			activeRock = null;
			activeRockSpawnTick = -1;
		}
	}

	@Subscribe
	public void onMenuOptionClicked(MenuOptionClicked event)
	{
		if (!config.enabled())
		{
			return;
		}
		if (MINE_OPTION.equalsIgnoreCase(event.getMenuOption()) && ROCK_IDS.contains(event.getId()))
		{
			int worldX = client.getTopLevelWorldView().getBaseX() + event.getParam0();
			int worldY = client.getTopLevelWorldView().getBaseY() + event.getParam1();
			int plane = client.getTopLevelWorldView().getPlane();
			trackedLocation = new WorldPoint(worldX, worldY, plane);

			if (state == State.IDLE)
			{
				activationTicksElapsed = 0;
				hasArrived = false;
				lastMiningXp = client.getSkillExperience(Skill.MINING);
				ticksSinceActivity = 0;
				state = State.MINING;
			}
			// Already MINING or PAUSED: just retarget. Resuming from PAUSED still needs a real
			// XP gain, not just a click -- see onStatChanged.
			return;
		}

		// Only a real world interaction (walking, or acting on another object/NPC/player/ground
		// item) counts as leaving the rock. UI navigation -- tabs, inventory, the special attack
		// orb, prayers, settings -- doesn't move the player or interrupt mining, so it shouldn't
		// pause either.
		if (state == State.MINING && isWorldInteraction(event))
		{
			state = State.PAUSED;
			ticksSincePaused = 0;
		}
	}

	/** Is the player's current animation a real pickaxe-mining swing, not just standing/idling? */
	private boolean isPlayingMiningAnimation()
	{
		Player localPlayer = client.getLocalPlayer();
		return localPlayer != null && MINING_ANIMATION_IDS.contains(localPlayer.getAnimation());
	}

	private static boolean isWorldInteraction(MenuOptionClicked event)
	{
		String name = event.getMenuAction().name();
		return name.equals("WALK") || name.startsWith("GAME_OBJECT_") || name.startsWith("NPC_")
			|| name.startsWith("PLAYER_") || name.startsWith("GROUND_ITEM_");
	}

	@Subscribe
	public void onStatChanged(StatChanged event)
	{
		if (event.getSkill() != Skill.MINING)
		{
			return;
		}
		int xp = event.getXp();
		if (lastMiningXp >= 0 && xp > lastMiningXp)
		{
			// A real gather landing is unambiguous proof of arrival -- the exact tile distance to
			// the clicked coordinate doesn't matter once this fires, so the travel-timeout can't
			// misfire on someone who's standing a normal few tiles off and genuinely mining.
			hasArrived = true;
			ticksSinceActivity = 0;
			if (state == State.PAUSED)
			{
				activationTicksElapsed = 0;
				state = State.MINING;
			}
		}
		lastMiningXp = xp;
	}

	@Subscribe
	public void onGameTick(GameTick tick)
	{
		if (!config.enabled() || state == State.IDLE)
		{
			return;
		}

		if (state == State.MINING)
		{
			activationTicksElapsed++;
			boolean away = steppedAway(); // also updates hasArrived as a side effect
			if (isPlayingMiningAnimation())
			{
				ticksSinceActivity = 0;
			}
			else
			{
				ticksSinceActivity++;
			}
			// Only count no-animation time against the player once they've actually arrived --
			// walking over has no mining animation either, and that's already covered by
			// steppedAway()'s own (much longer) travel-timeout grace.
			boolean idleTooLong = hasArrived && ticksSinceActivity >= NO_ACTIVITY_TICKS;
			if (away || isTrackedTileInactive() || idleTooLong)
			{
				state = State.PAUSED;
				ticksSincePaused = 0;
			}
			return;
		}

		ticksSincePaused++;
		if (ticksSincePaused * TICK_SECONDS >= config.hideDelay())
		{
			reset();
		}
	}

	/**
	 * Reads the specific tile you're mining fresh every tick, rather than trusting a
	 * separately-tracked "which rock is active" reference -- that reference can be stale if a
	 * new rock's spawn event and this one's despawn fire in an unexpected order, or if there's
	 * no despawn event at all. This can't miss: it just asks "is id 39095 still here right now."
	 */
	private boolean isTrackedTileInactive()
	{
		if (trackedLocation == null)
		{
			return false;
		}
		WorldView wv = client.getTopLevelWorldView();
		if (wv == null || wv.getScene() == null)
		{
			return false;
		}
		Tile[][][] tiles = wv.getScene().getTiles();
		int plane = trackedLocation.getPlane();
		int sceneX = trackedLocation.getX() - wv.getBaseX();
		int sceneY = trackedLocation.getY() - wv.getBaseY();
		if (plane < 0 || plane >= tiles.length || sceneX < 0 || sceneX >= tiles[plane].length
			|| sceneY < 0 || sceneY >= tiles[plane][sceneX].length)
		{
			return false;
		}
		Tile tile = tiles[plane][sceneX][sceneY];
		if (tile == null || tile.getGameObjects() == null)
		{
			return false;
		}
		for (GameObject obj : tile.getGameObjects())
		{
			if (obj != null && obj.getId() == ACTIVE_ID)
			{
				return false;
			}
		}
		return true;
	}

	/**
	 * Clicking "Mine" auto-walks the player to the rock first, so they can be several tiles
	 * away for a few ticks right after the click -- that's not "stepped away" yet. Only once
	 * they've actually arrived does moving back off the rock count, so walking there doesn't
	 * immediately re-pause itself. This also catches movement that never fires a menu click
	 * (keybinds, minimap drags), which a click-only check would miss entirely.
	 */
	private boolean steppedAway()
	{
		if (client.getLocalPlayer() == null || trackedLocation == null)
		{
			return false;
		}
		int distance = client.getLocalPlayer().getWorldLocation().distanceTo(trackedLocation);
		if (distance <= ARRIVE_RADIUS)
		{
			hasArrived = true;
		}
		if (hasArrived)
		{
			return distance > DEPART_RADIUS;
		}
		return activationTicksElapsed > MAX_TRAVEL_TICKS;
	}

	private void reset()
	{
		state = State.IDLE;
		trackedLocation = null;
		activationTicksElapsed = 0;
		ticksSincePaused = 0;
		lastMiningXp = -1;
		hasArrived = false;
		ticksSinceActivity = 0;
	}

	boolean overlayActive()
	{
		return config.enabled() && state == State.MINING && activationTicksElapsed * TICK_SECONDS >= config.activationDelay();
	}

	/** Ticks since the currently-active rock spawned, or 0 if we haven't observed its spawn (e.g. it was already active when you arrived). */
	int ticksSinceActiveSpawn()
	{
		if (activeRock == null || activeRockSpawnTick < 0)
		{
			return 0;
		}
		return Math.max(0, client.getTickCount() - activeRockSpawnTick);
	}

	/**
	 * Counts down linearly across the full 92-110 window to MAX_MOVE_TICK, matching the reference
	 * "Daeyalt Essence Mine" plugin's own timer (verified against it as more accurate rock-to-rock)
	 * rather than our own promise-only-the-guaranteed-floor estimate. The real despawn is random
	 * somewhere in that window, so this can still read a small positive number at the moment the
	 * rock actually moves -- but since isTrackedTileInactive() pauses (and hides the overlay)
	 * instantly on the real despawn regardless of what this number says, it's purely informational
	 * and never needs to go negative. Flash/critical coloring (driven by the existing Flash Alert
	 * thresholds) is what signals "now in the uncertain part of the window", same as that
	 * reference's green/yellow switch at tick 92.
	 */
	int ticksRemaining()
	{
		return Math.max(0, MAX_MOVE_TICK - ticksSinceActiveSpawn());
	}

	double tickCycleFraction()
	{
		return Math.min(1.0, ticksSinceActiveSpawn() / (double) MAX_MOVE_TICK);
	}

	static double tickSeconds()
	{
		return TICK_SECONDS;
	}
}
