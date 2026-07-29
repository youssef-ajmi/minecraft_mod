package com.example.mixin;

import com.example.item.ModItems;

import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(Player.class)
public class PlayerAttackParticleMixin {
	@Inject(at = @At("TAIL"), method = "attack")
	private void onAttack(Entity target, CallbackInfo ci) {
		Player player = (Player) (Object) this;
		ItemStack held = player.getMainHandItem();

		if (held.is(ModItems.SUN_BREATHERS_BLADE)) {
			Level level = player.level();

			if (level.isClientSide()) {
				for (int i = 0; i < 5; i++) {
					double x = target.getX() + (level.getRandom().nextDouble() - 0.5) * target.getBbWidth();
					double y = target.getY() + level.getRandom().nextDouble() * target.getBbHeight();
					double z = target.getZ() + (level.getRandom().nextDouble() - 0.5) * target.getBbWidth();
					level.addParticle(ParticleTypes.FLAME, x, y, z, 0.0, 0.05, 0.0);
				}
				level.addParticle(ParticleTypes.LAVA, target.getX(), target.getY() + target.getBbHeight() / 2.0, target.getZ(), 0.0, 0.0, 0.0);
			} else if (level instanceof ServerLevel serverLevel) {
				serverLevel.sendParticles(
					ParticleTypes.FLAME,
					target.getX(), target.getY() + target.getBbHeight() / 2.0, target.getZ(),
					8,
					target.getBbWidth() / 2.0, target.getBbHeight() / 2.0, target.getBbWidth() / 2.0,
					0.05
				);
				serverLevel.sendParticles(
					ParticleTypes.LAVA,
					target.getX(), target.getY() + target.getBbHeight() / 2.0, target.getZ(),
					3,
					target.getBbWidth() / 3.0, target.getBbHeight() / 3.0, target.getBbWidth() / 3.0,
					0.1
				);
			}
		}
	}
}
