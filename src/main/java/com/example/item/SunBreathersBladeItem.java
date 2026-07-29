package com.example.item;

import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

public class SunBreathersBladeItem extends Item {

	private static final int MAX_CHARGE_TIME = 60;
	private static final int MIN_CHARGE_TIME = 20;
	private static final int COOLDOWN_TIME = 100;
	private static final int HINOKAMI_COOLDOWN = 200;
	private static final double AOE_RADIUS = 3.0;
	private static final float AOE_DAMAGE = 6.0F;
	private static final float DIRECT_BONUS = 4.0F;
	private static final float HINOKAMI_DAMAGE = 100.0F;

	public SunBreathersBladeItem(Properties properties) {
		super(properties);
	}

	@Override
	public InteractionResult use(Level level, Player player, InteractionHand hand) {
		ItemStack stack = player.getItemInHand(hand);
		if (player.getCooldowns().isOnCooldown(stack)) {
			return InteractionResult.FAIL;
		}

		if (player.hasEffect(MobEffects.REGENERATION)) {
			if (!level.isClientSide()) {
				performHinokamiKagura((ServerLevel) level, player, stack);
			}
			return InteractionResult.CONSUME;
		}

		player.startUsingItem(hand);
		return InteractionResult.CONSUME;
	}

	@Override
	public int getUseDuration(ItemStack stack, LivingEntity entity) {
		return 72000;
	}

	@Override
	public void onUseTick(Level level, LivingEntity entity, ItemStack stack, int ticksRemaining) {
		if (!(entity instanceof Player player)) return;

		int chargeTime = getUseDuration(stack, entity) - ticksRemaining;

		if (level instanceof ServerLevel serverLevel) {
			double progress = Math.min(chargeTime / (double) MAX_CHARGE_TIME, 1.0);
			int count = (int) (progress * 4) + 1;

			serverLevel.sendParticles(
				ParticleTypes.FLAME,
				player.getX(), player.getY() + 1.2, player.getZ(),
				count,
				0.3, 0.3, 0.3,
				0.02
			);

			if (progress >= 1.0) {
				serverLevel.sendParticles(
					ParticleTypes.LAVA,
					player.getX(), player.getY() + 1.0, player.getZ(),
					1,
					0.5, 0.5, 0.5,
					0.01
				);
			}
		}
	}

	@Override
	public boolean releaseUsing(ItemStack stack, Level level, LivingEntity entity, int timeCharged) {
		if (!(entity instanceof Player player)) return false;
		if (level.isClientSide()) return true;

		int chargeTime = getUseDuration(stack, entity) - timeCharged;

		if (chargeTime >= MIN_CHARGE_TIME) {
			performSpecialAttack((ServerLevel) level, player, stack, chargeTime);
			return true;
		}
		return false;
	}

	private void performHinokamiKagura(ServerLevel level, Player player, ItemStack stack) {
		Vec3 eyePos = player.getEyePosition();
		Vec3 lookVec = player.getLookAngle();
		Vec3 endPos = eyePos.add(lookVec.scale(6.0));

		AABB searchBox = new AABB(eyePos, endPos).inflate(2.5);
		Entity target = null;
		double closestDistSq = 7.0 * 7.0;

		for (Entity e : level.getEntities(player, searchBox)) {
			if (e instanceof LivingEntity living && living.isAlive() && !living.is(player)) {
				double distSq = eyePos.distanceToSqr(e.position());
				if (distSq < closestDistSq && e.getBoundingBox().clip(eyePos, endPos).isPresent()) {
					closestDistSq = distSq;
					target = e;
				}
			}
		}

		Vec3 center = target != null ? target.position() : endPos;

		if (target instanceof Player targetPlayer) {
			crashTotem(targetPlayer);
		}

		if (target != null) {
			target.hurt(player.damageSources().playerAttack(player), HINOKAMI_DAMAGE);
			target.igniteForSeconds(8.0F);
		}

		for (Entity e : level.getEntities(player, new AABB(center, center).inflate(4.0))) {
			if (e instanceof LivingEntity living && living.isAlive() && !living.is(player) && e != target) {
				living.hurt(player.damageSources().playerAttack(player), 15.0F);
				living.igniteForSeconds(5.0F);
			}
		}

		level.sendParticles(ParticleTypes.FLAME, center.x, center.y + 0.5, center.z, 80, 2.0, 1.0, 2.0, 0.3);
		level.sendParticles(ParticleTypes.LAVA, center.x, center.y + 0.5, center.z, 30, 1.5, 0.5, 1.5, 0.15);
		level.sendParticles(ParticleTypes.EXPLOSION, center.x, center.y + 0.5, center.z, 3, 0.5, 0.5, 0.5, 0);
		level.sendParticles(ParticleTypes.SWEEP_ATTACK, center.x, center.y + 0.5, center.z, 1, 0, 0, 0, 0);

		level.playSound(null, player.getX(), player.getY(), player.getZ(),
			SoundEvents.FIRECHARGE_USE, SoundSource.PLAYERS, 2.0F, 0.5F);
		level.playSound(null, player.getX(), player.getY(), player.getZ(),
			SoundEvents.GENERIC_EXPLODE, SoundSource.PLAYERS, 2.0F, 0.8F);

		player.removeEffect(MobEffects.REGENERATION);
		player.getCooldowns().addCooldown(stack, HINOKAMI_COOLDOWN);
		stack.hurtAndBreak(5, player, EquipmentSlot.MAINHAND);
	}

	private static void crashTotem(Player target) {
		ItemStack main = target.getMainHandItem();
		ItemStack off = target.getOffhandItem();
		if (main.is(Items.TOTEM_OF_UNDYING)) {
			main.shrink(1);
		}
		if (off.is(Items.TOTEM_OF_UNDYING)) {
			off.shrink(1);
		}
	}

	private void performSpecialAttack(ServerLevel level, Player player, ItemStack stack, int chargeTime) {
		float charge = Math.min((float) chargeTime / MAX_CHARGE_TIME, 1.0F);

		double reach = 4.5;
		Vec3 eyePos = player.getEyePosition();
		Vec3 lookVec = player.getLookAngle();
		Vec3 endPos = eyePos.add(lookVec.scale(reach));

		AABB searchBox = new AABB(eyePos, endPos).inflate(2.0);

		Entity target = null;
		double closestDistSq = (reach + 1) * (reach + 1);

		for (Entity e : level.getEntities(player, searchBox)) {
			if (e instanceof LivingEntity living && living.isAlive() && !living.is(player)) {
				AABB entityBox = e.getBoundingBox();
				double distSq = eyePos.distanceToSqr(e.position());
				if (distSq < closestDistSq && entityBox.clip(eyePos, endPos).isPresent()) {
					closestDistSq = distSq;
					target = e;
				}
			}
		}

		Vec3 center;
		if (target != null) {
			center = target.position();
			target.hurt(player.damageSources().playerAttack(player), DIRECT_BONUS + DIRECT_BONUS * charge);
			target.igniteForSeconds(3.0F + 2.0F * charge);
		} else {
			center = endPos;
		}

		for (Entity e : level.getEntities(player, new AABB(center, center).inflate(AOE_RADIUS))) {
			if (e instanceof LivingEntity living && living.isAlive() && !living.is(player)) {
				if (e != target) {
					living.hurt(player.damageSources().playerAttack(player), AOE_DAMAGE * charge);
					living.igniteForSeconds(3.0F);
				}
			}
		}

		level.sendParticles(
			ParticleTypes.FLAME,
			center.x, center.y, center.z,
			40,
			AOE_RADIUS * 0.5, 0.5, AOE_RADIUS * 0.5,
			0.15
		);
		level.sendParticles(
			ParticleTypes.LAVA,
			center.x, center.y + 0.5, center.z,
			15,
			1.0, 0.5, 1.0,
			0.1
		);
		level.sendParticles(
			ParticleTypes.EXPLOSION,
			center.x, center.y + 0.5, center.z,
			1,
			0, 0, 0,
			0
		);

		level.playSound(null, player.getX(), player.getY(), player.getZ(),
			SoundEvents.FIRECHARGE_USE, SoundSource.PLAYERS,
			1.0F, 0.8F + 0.4F * charge);

		player.getCooldowns().addCooldown(stack, COOLDOWN_TIME);

		stack.hurtAndBreak(2, player, EquipmentSlot.MAINHAND);
	}
}
