package com.fracturesmp;

import com.fracturesmp.forge.ModBlocks;
import com.fracturesmp.forge.ModItems;
import com.fracturesmp.forge.ModMenus;
import com.fracturesmp.strain.StrainDisplay;
import com.fracturesmp.strain.StrainManager;
import com.fracturesmp.weapon.Achievements;
import com.fracturesmp.weapon.CooldownHud;
import com.fracturesmp.weapon.Imbues;
import com.fracturesmp.weapon.WeaponWear;
import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.command.v2.CommandRegistrationCallback;
import net.fabricmc.fabric.api.entity.event.v1.ServerLivingEntityEvents;
import net.fabricmc.fabric.api.entity.event.v1.ServerPlayerEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.projectile.arrow.AbstractArrow;
import net.minecraft.world.item.ItemStack;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import com.fracturesmp.weapon.Overload;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerEntityEvents;
import com.fracturesmp.weapon.Tremor;
import com.fracturesmp.weapon.ModEntities;

public class FractureSMP implements ModInitializer {
	public static final String MOD_ID = "fracturesmp";
	public static final Logger LOGGER = LoggerFactory.getLogger(MOD_ID);

	private static int saveCounter = 0;

	@Override
	public void onInitialize() {
		ModBlocks.register();
		ModItems.register();
		ModMenus.register();
		FractureConfig.load();
		StrainManager.load();
		ModEntities.register();

		// The /fracture command.
		CommandRegistrationCallback.EVENT.register((dispatcher, buildContext, selection) ->
				FractureCommands.register(dispatcher));

		ServerEntityEvents.ENTITY_LOAD.register(Overload::onArrowLoad);
		ServerEntityEvents.ENTITY_LOAD.register(Tremor::onEntityLoad);
		ServerLivingEntityEvents.ALLOW_DAMAGE.register(Tremor::onAllowDamage);
		ServerLivingEntityEvents.ALLOW_DEATH.register(Tremor::onAllowDeath);

		// Every game tick: recovery for online players, then refresh bar, speed and effects.
		ServerTickEvents.END_SERVER_TICK.register(server -> {
				Tremor.tick(server);
			for (ServerPlayer player : server.getPlayerList().getPlayers()) {
				StrainManager.get(player.getUUID()).tick();
				StrainDisplay.update(player);
				StrainEffects.update(player);
				Imbues.tick(player);
				CooldownHud.tick(player);
				Achievements.tick(player);
				Overload.tick(player);
			}
			// Save every 30 seconds in case of a crash.
			saveCounter++;
			if (saveCounter >= 600) {
				saveCounter = 0;
				StrainManager.save();
			}
		});

		// Every time a living thing takes damage.
		ServerLivingEntityEvents.AFTER_DAMAGE.register((entity, source, baseDamage, damageTaken, blocked) -> {
			if (entity instanceof ServerPlayer victim) {
				boolean fromPlayer = source.getEntity() instanceof ServerPlayer attacker && attacker != victim;
				boolean pvpOnly = FractureConfig.get("pvp_only") == 1;
				if (!pvpOnly || fromPlayer) {
					StrainManager.get(victim.getUUID()).addDamage(damageTaken);
				}
			}
			// Hitting another player keeps the attacker "in combat".
			if (source.getEntity() instanceof ServerPlayer attacker && attacker != entity) {
				StrainManager.get(attacker.getUUID()).touchCombat();
			}
			// Hits on players wear down the attacker's weapon.
			// (Static's chain lightning hits are skipped: only the real swing wears the weapon.)
			if (entity instanceof ServerPlayer target
					&& source.isDirect()
					&& source.getEntity() instanceof ServerPlayer hitter
					&& hitter != target
					&& !Imbues.isChaining()
					&& FractureConfig.get("weapon_wear") == 1) {
				ItemStack weapon = hitter.getMainHandItem();
				if (WeaponWear.isWeapon(weapon)) {
					WeaponWear.addWear(weapon, FractureConfig.get("weapon_wear_per_hit"));
				}
			}
			// Arrows and bolts that hit a player wear down the bow or crossbow that fired them.
			// (Wear comes from hits, not from shooting.)
			if (entity instanceof ServerPlayer arrowTarget
					&& source.getDirectEntity() instanceof AbstractArrow arrow
					&& source.getEntity() instanceof ServerPlayer shooter
					&& shooter != arrowTarget
					&& FractureConfig.get("weapon_wear") == 1) {
				ItemStack fired = arrow.getWeaponItem();
				if (WeaponWear.isRanged(fired)) {
					ItemStack bow = WeaponWear.findFiredFrom(shooter, fired);
					if (!bow.isEmpty()) {
						WeaponWear.addWear(bow, FractureConfig.get("weapon_wear_per_hit"));
					}
				}
			}
			// Imbued weapons trigger their effect on direct hits (players and mobs).
			if (source.isDirect()
					&& source.getEntity() instanceof ServerPlayer striker
					&& striker != entity) {
				Imbues.onHit(striker, entity, striker.getMainHandItem());
			}
		});

		// Dying resets Strain.
		ServerPlayerEvents.AFTER_RESPAWN.register((oldPlayer, newPlayer, alive) ->
				StrainManager.get(newPlayer.getUUID()).reset());

		// Leaving the game removes the bar and saves Strain.
		ServerPlayerEvents.LEAVE.register(player -> {
			StrainDisplay.remove(player.getUUID());
			StrainManager.save();
		});

		// Closing the world or server saves Strain.
		ServerLifecycleEvents.SERVER_STOPPING.register(server -> StrainManager.save());

		LOGGER.info("FractureSMP loaded");
	}
}