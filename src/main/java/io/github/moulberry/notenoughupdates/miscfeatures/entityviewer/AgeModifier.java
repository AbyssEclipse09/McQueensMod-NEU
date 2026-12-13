/*
 * Copyright (C) 2022 NotEnoughUpdates contributors
 *
 * This file is part of NotEnoughUpdates.
 *
 * NotEnoughUpdates is free software: you can redistribute it
 * and/or modify it under the terms of the GNU Lesser General Public
 * License as published by the Free Software Foundation, either
 * version 3 of the License, or (at your option) any later version.
 *
 * NotEnoughUpdates is distributed in the hope that it will be useful,
 * but WITHOUT ANY WARRANTY; without even the implied warranty of
 * MERCHANTABILITY or FITNESS FOR A PARTICULAR PURPOSE. See the GNU
 * Lesser General Public License for more details.
 *
 * You should have received a copy of the GNU Lesser General Public License
 * along with NotEnoughUpdates. If not, see <https://www.gnu.org/licenses/>.
 */

package io.github.moulberry.notenoughupdates.miscfeatures.entityviewer;

import com.google.gson.JsonObject;
import net.minecraft.entity.EntityAgeable;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.item.EntityArmorStand;
import net.minecraft.entity.monster.EntityZombie;

import java.lang.reflect.Field;
import java.lang.reflect.Method;

public class AgeModifier extends EntityViewerModifier {
	private static Field growingAgeField = null;
	private static boolean growingAgeChecked = false;
	private static Method setSmallMethod = null;
	private static boolean setSmallChecked = false;

	private static void setGrowingAgeSafely(EntityAgeable entity, int age) {
		try {
			if (!growingAgeChecked) {
				growingAgeChecked = true;
				String[] names = {"field_175504_a", "growingAge"};
				for (String n : names) {
					try {
						Field f = EntityAgeable.class.getDeclaredField(n);
						f.setAccessible(true);
						growingAgeField = f;
						break;
					} catch (Exception ignored) {
					}
				}
			}
			if (growingAgeField != null) {
				growingAgeField.setInt(entity, age);
			}
		} catch (Throwable ignored) {
		}
	}

	private static void setArmorStandSmallSafely(EntityArmorStand entity, boolean small) {
		try {
			if (!setSmallChecked) {
				setSmallChecked = true;
				String[] names = {"func_175420_a", "setSmall"};
				for (String n : names) {
					try {
						Method m = EntityArmorStand.class.getDeclaredMethod(n, boolean.class);
						m.setAccessible(true);
						setSmallMethod = m;
						break;
					} catch (Exception ignored) {
					}
				}
			}
			if (setSmallMethod != null) {
				setSmallMethod.invoke(entity, Boolean.valueOf(small));
			}
		} catch (Throwable ignored) {
		}
	}

	@Override
	public EntityLivingBase applyModifier(EntityLivingBase base, JsonObject info) {
		boolean baby = info.has("baby") && info.get("baby").getAsBoolean();
		if (base instanceof EntityAgeable) {
			setGrowingAgeSafely((EntityAgeable) base, baby ? -1 : 1);
			return base;
		}
		if (base instanceof EntityZombie) {
			((EntityZombie) base).setChild(baby);
			return base;
		}
		if (base instanceof EntityArmorStand) {
			setArmorStandSmallSafely((EntityArmorStand) base, baby);
			return base;
		}
		System.out.println("Cannot apply age to a non ageable entity: " + base);
		return null;
	}
}
