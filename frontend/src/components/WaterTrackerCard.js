import React from 'react';
import { View, Text, StyleSheet, Pressable } from 'react-native';
import { Feather } from '@expo/vector-icons';
import { useTheme } from '../context/ThemeContext';
import { getCardElevation } from '../theme/colors';

/**
 * Minimal Tek Satır Su Takibi Yüzeyi (Editorial Performance)
 * - Pastel ikon kutusu yok; sade su çizgi ikonu + rakam + ince 4px mavi bar + kompakt -250 / +250 aksiyonları.
 */
export default function WaterTrackerCard({ water, onAddWater, onRemoveWater, loading }) {
  const { colors } = useTheme();

  const currentMl = Math.max(0, water?.currentMl ?? 0);
  const targetMl = water?.targetMl ?? 2500;
  const barPct = targetMl > 0 ? Math.min(100, Math.max(0, (currentMl / targetMl) * 100)) : 0;

  return (
    <View
      style={[
        styles.rowCard,
        {
          backgroundColor: colors.surface,
          borderColor: colors.border,
        },
        getCardElevation(colors),
      ]}
    >
      <Feather name="droplet" size={18} color={colors.water} />

      <View style={styles.midCol}>
        <View style={styles.labelRow}>
          <Text style={[styles.waterTitle, { color: colors.textPrimary }]}>Su</Text>
          <Text style={[styles.waterVal, { color: colors.textPrimary }]}>
            {currentMl}
            <Text style={[styles.waterTarget, { color: colors.textSecondary }]}>
              {' '}/ {targetMl} ml
            </Text>
          </Text>
        </View>
        <View style={[styles.track, { backgroundColor: colors.surfaceMuted }]}>
          <View
            style={[
              styles.fill,
              { width: `${barPct}%`, backgroundColor: colors.water },
            ]}
          />
        </View>
      </View>

      <View style={styles.actions}>
        <Pressable
          style={({ pressed }) => [
            styles.stepBtn,
            {
              backgroundColor: colors.surfaceMuted,
              opacity: currentMl <= 0 ? 0.4 : pressed ? 0.75 : 1,
            },
          ]}
          onPress={() => onRemoveWater && onRemoveWater(250)}
          disabled={loading || currentMl <= 0}
        >
          <Text style={[styles.stepBtnText, { color: colors.textPrimary }]}>-250</Text>
        </Pressable>

        <Pressable
          style={({ pressed }) => [
            styles.stepBtn,
            {
              backgroundColor: colors.water,
              opacity: pressed || loading ? 0.82 : 1,
            },
          ]}
          onPress={() => onAddWater && onAddWater(250)}
          disabled={loading}
        >
          <Text style={styles.stepAddText}>+250</Text>
        </Pressable>
      </View>
    </View>
  );
}

const styles = StyleSheet.create({
  rowCard: {
    flexDirection: 'row',
    alignItems: 'center',
    borderRadius: 18,
    paddingHorizontal: 14,
    paddingVertical: 13,
    marginHorizontal: 16,
    marginBottom: 14,
    borderWidth: 1,
    gap: 12,
  },
  midCol: {
    flex: 1,
  },
  labelRow: {
    flexDirection: 'row',
    alignItems: 'baseline',
    justifyContent: 'space-between',
    marginBottom: 7,
    gap: 8,
  },
  waterTitle: {
    fontSize: 13,
    fontWeight: '700',
  },
  waterVal: {
    fontSize: 13,
    fontWeight: '700',
    fontVariant: ['tabular-nums'],
  },
  waterTarget: {
    fontSize: 12,
    fontWeight: '500',
    fontVariant: ['tabular-nums'],
  },
  track: {
    height: 4,
    borderRadius: 2,
    overflow: 'hidden',
  },
  fill: {
    height: '100%',
    borderRadius: 2,
  },
  actions: {
    flexDirection: 'row',
    alignItems: 'center',
    gap: 6,
  },
  stepBtn: {
    height: 32,
    paddingHorizontal: 10,
    borderRadius: 999,
    justifyContent: 'center',
    alignItems: 'center',
  },
  stepBtnText: {
    fontSize: 12,
    fontWeight: '700',
    fontVariant: ['tabular-nums'],
  },
  stepAddText: {
    color: '#FFFFFF',
    fontSize: 12,
    fontWeight: '700',
    fontVariant: ['tabular-nums'],
  },
});
