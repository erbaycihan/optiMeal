import React from 'react';
import { View, Text, StyleSheet } from 'react-native';
import { Feather } from '@expo/vector-icons';
import { useTheme } from '../context/ThemeContext';
import { getCardElevation } from '../theme/colors';
import CircularProgressRing from './CircularProgressRing';
import { calculateTargetTimeline, getDynamicGoalMode } from '../utils/nutritionUtils';

/**
 * Tek Parça Kalori ve Makro Hero Kartı (Aydınlık/Karanlık Tam Uyumlu)
 * - Dairesel kalori halkası + Alınan / Hedef / Kilo Hedefi sütunu + 3 Makro şeridi tek blokta.
 */
export default function CalorieRingCard({
  totals,
  targets,
  profile,
  calorieBankingEnabled = false,
  effectiveTargetKcal = null,
  calorieBankingAdjustment = 0,
}) {
  const { colors } = useTheme();

  const baseTargetKcal = targets?.kcal ? Math.round(targets.kcal) : 2000;
  const targetKcal =
    calorieBankingEnabled && effectiveTargetKcal
      ? Math.round(effectiveTargetKcal)
      : baseTargetKcal;
  const adjustment = Math.round(calorieBankingAdjustment || 0);

  const consumedKcal = totals?.kcal ? Math.round(totals.kcal) : 0;
  const remainingKcal = Math.max(0, targetKcal - consumedKcal);
  const ratio = targetKcal > 0 ? consumedKcal / targetKcal : 0;
  const isOver = consumedKcal > targetKcal;

  const goalTitle = getDynamicGoalMode(
    profile?.currentWeight,
    profile?.targetWeight,
    profile?.goal
  );
  const timeline = calculateTargetTimeline(profile);

  const weightSummary = profile
    ? timeline.isCompleted
      ? `${profile.currentWeight} kg • Koruma`
      : `${profile.currentWeight} → ${profile.targetWeight} kg • ${timeline.weeksRemaining} Hf`
    : 'Profil bekleniyor';

  const macros = [
    {
      key: 'protein',
      label: 'Protein',
      current: Math.round(totals?.protein || 0),
      target: Math.round(targets?.protein || 120),
      color: colors.protein,
    },
    {
      key: 'carbs',
      label: 'Karbonhidrat',
      current: Math.round(totals?.carbs || 0),
      target: Math.round(targets?.carbs || 220),
      color: colors.carbs,
    },
    {
      key: 'fat',
      label: 'Yağ',
      current: Math.round(totals?.fat || 0),
      target: Math.round(targets?.fat || 60),
      color: colors.fat,
    },
  ];

  const overKcal = isOver ? consumedKcal - targetKcal : 0;

  return (
    <View
      style={[
        styles.heroCard,
        {
          backgroundColor: colors.heroBg,
          borderColor: colors.heroBorder,
        },
        getCardElevation(colors),
      ]}
    >
      {/* Üst Satır: Sade hedef etiketi + sağda Telafi / Aşım veya Hedef */}
      <View style={styles.topRow}>
        <Text style={[styles.goalLabel, { color: colors.heroTextMuted }]} numberOfLines={1}>
          {goalTitle}
        </Text>

        {calorieBankingEnabled ? (
          <View style={[styles.bankingTag, { borderColor: colors.heroBorder, backgroundColor: colors.heroSubtleBg }]}>
            <Feather
              name="sliders"
              size={11}
              color={adjustment < 0 ? colors.fat : colors.heroAccent}
            />
            <Text
              style={[
                styles.bankingTagText,
                { color: adjustment < 0 ? colors.fat : colors.heroAccent },
              ]}
            >
              {adjustment !== 0
                ? `Telafi ${adjustment > 0 ? '+' : ''}${adjustment} kcal`
                : 'Telafi Aktif'}
            </Text>
          </View>
        ) : isOver ? (
          <View style={[styles.overBadge, { backgroundColor: colors.dangerLight }]}>
            <Text style={[styles.overBadgeText, { color: colors.danger }]}>
              +{overKcal} kcal fazla
            </Text>
          </View>
        ) : (
          <Text style={[styles.topTargetText, { color: colors.heroTextMuted }]}>
            Hedef <Text style={{ color: colors.heroText, fontWeight: '700' }}>{targetKcal}</Text> kcal
          </Text>
        )}
      </View>

      {/* Orta Alan: Sol Dairesel Halka (116x116) + Sağ 3 Dikey Metrik */}
      <View style={styles.midRow}>
        <CircularProgressRing
          size={116}
          strokeWidth={9}
          progress={Math.min(1, Math.max(0, ratio))}
          activeColor={isOver ? colors.danger : colors.ringAccent}
          trackColor={colors.heroTrack}
          innerBgColor={colors.heroBg}
        >
          <Text
            style={[
              styles.ringHeroVal,
              { color: isOver ? colors.danger : colors.heroText },
            ]}
            numberOfLines={1}
            adjustsFontSizeToFit
          >
            {isOver ? `+${overKcal}` : remainingKcal}
          </Text>
          <Text
            style={[
              styles.ringHeroLbl,
              { color: isOver ? colors.danger : colors.heroTextMuted },
            ]}
          >
            {isOver ? 'kcal fazla' : 'kalan kcal'}
          </Text>
        </CircularProgressRing>

        <View style={styles.metricsCol}>
          <View style={styles.metricLine}>
            <Text style={[styles.metricKey, { color: colors.heroTextMuted }]}>Alınan</Text>
            <Text style={[styles.metricVal, { color: colors.heroText }]}>
              {consumedKcal} <Text style={[styles.metricUnit, { color: colors.heroTextMuted }]}>kcal</Text>
            </Text>
          </View>

          <View style={[styles.metricHairline, { backgroundColor: colors.heroBorder }]} />

          <View style={styles.metricLine}>
            <Text style={[styles.metricKey, { color: colors.heroTextMuted }]}>Hedef</Text>
            <Text style={[styles.metricVal, { color: colors.heroText }]}>
              {targetKcal} <Text style={[styles.metricUnit, { color: colors.heroTextMuted }]}>kcal</Text>
            </Text>
          </View>

          <View style={[styles.metricHairline, { backgroundColor: colors.heroBorder }]} />

          <View style={styles.metricLine}>
            <Text style={[styles.metricKey, { color: colors.heroTextMuted }]}>Kilo Hedefi</Text>
            <Text
              style={[styles.metricWeightVal, { color: colors.heroText }]}
              numberOfLines={1}
            >
              {weightSummary}
            </Text>
          </View>
        </View>
      </View>

      {/* İnce 1px Ayırıcı + 3 Makro Sütunu (Aynı Hero Kart İçinde) */}
      <View style={[styles.macroSection, { borderTopColor: colors.heroBorder }]}>
        {macros.map((m) => {
          const pct = m.target > 0 ? Math.min(100, Math.max(0, (m.current / m.target) * 100)) : 0;
          const isMacroOver = m.target > 0 && m.current > m.target * 1.1;
          const overGrams = isMacroOver ? Math.max(1, m.current - m.target) : 0;
          const activeMacroColor = isMacroOver ? colors.danger : m.color;
          return (
            <View key={m.key} style={styles.macroCol}>
              <View style={styles.macroTitleRow}>
                <View style={[styles.macroDot, { backgroundColor: activeMacroColor }]} />
                <Text style={[styles.macroLabel, { color: colors.heroTextMuted }]} numberOfLines={1}>
                  {m.label}
                </Text>
              </View>

              <View style={[styles.macroTrack, { backgroundColor: colors.heroTrack }]}>
                <View
                  style={[
                    styles.macroFill,
                    { width: `${pct}%`, backgroundColor: activeMacroColor },
                  ]}
                />
              </View>

              <Text style={[styles.macroNums, { color: isMacroOver ? colors.danger : colors.heroText }]}>
                {m.current}
                <Text style={[styles.macroDenom, { color: colors.heroTextMuted }]}> / {m.target}g</Text>
              </Text>

              {isMacroOver && (
                <Text style={[styles.macroOverText, { color: colors.danger }]} numberOfLines={1}>
                  +{overGrams}g fazla
                </Text>
              )}
            </View>
          );
        })}
      </View>
    </View>
  );
}

const styles = StyleSheet.create({
  heroCard: {
    borderRadius: 24,
    padding: 20,
    marginHorizontal: 16,
    marginTop: 8,
    marginBottom: 12,
    borderWidth: 1,
  },
  topRow: {
    flexDirection: 'row',
    alignItems: 'center',
    justifyContent: 'space-between',
    marginBottom: 18,
    gap: 10,
  },
  goalLabel: {
    fontSize: 12,
    fontWeight: '600',
    letterSpacing: 0.2,
    flexShrink: 1,
  },
  topTargetText: {
    fontSize: 12,
    fontWeight: '500',
    fontVariant: ['tabular-nums'],
  },
  bankingTag: {
    flexDirection: 'row',
    alignItems: 'center',
    gap: 5,
    paddingHorizontal: 9,
    paddingVertical: 3,
    borderRadius: 999,
    borderWidth: 1,
  },
  bankingTagText: {
    fontSize: 11,
    fontWeight: '600',
    fontVariant: ['tabular-nums'],
  },
  overBadge: {
    paddingHorizontal: 9,
    paddingVertical: 3,
    borderRadius: 999,
  },
  overBadgeText: {
    fontSize: 11,
    fontWeight: '700',
    fontVariant: ['tabular-nums'],
  },
  midRow: {
    flexDirection: 'row',
    alignItems: 'center',
    gap: 20,
  },
  ringHeroVal: {
    fontSize: 28,
    fontWeight: '700',
    letterSpacing: -0.8,
    fontVariant: ['tabular-nums'],
  },
  ringHeroLbl: {
    fontSize: 11,
    fontWeight: '500',
    marginTop: 1,
  },
  metricsCol: {
    flex: 1,
    gap: 9,
  },
  metricLine: {
    flexDirection: 'row',
    alignItems: 'baseline',
    justifyContent: 'space-between',
    gap: 8,
  },
  metricKey: {
    fontSize: 12,
    fontWeight: '500',
  },
  metricVal: {
    fontSize: 15,
    fontWeight: '700',
    fontVariant: ['tabular-nums'],
  },
  metricUnit: {
    fontSize: 11,
    fontWeight: '500',
  },
  metricWeightVal: {
    fontSize: 12,
    fontWeight: '600',
    fontVariant: ['tabular-nums'],
    flexShrink: 1,
    textAlign: 'right',
  },
  metricHairline: {
    height: 1,
    opacity: 0.7,
  },
  macroSection: {
    flexDirection: 'row',
    marginTop: 18,
    paddingTop: 16,
    borderTopWidth: 1,
    gap: 14,
  },
  macroCol: {
    flex: 1,
  },
  macroTitleRow: {
    flexDirection: 'row',
    alignItems: 'center',
    gap: 6,
    marginBottom: 7,
  },
  macroDot: {
    width: 6,
    height: 6,
    borderRadius: 3,
  },
  macroLabel: {
    fontSize: 11,
    fontWeight: '600',
  },
  macroTrack: {
    height: 4,
    borderRadius: 2,
    overflow: 'hidden',
    marginBottom: 7,
  },
  macroFill: {
    height: '100%',
    borderRadius: 2,
  },
  macroNums: {
    fontSize: 12,
    fontWeight: '700',
    fontVariant: ['tabular-nums'],
  },
  macroDenom: {
    fontSize: 11,
    fontWeight: '500',
    fontVariant: ['tabular-nums'],
  },
  macroOverText: {
    fontSize: 10.5,
    fontWeight: '700',
    marginTop: 2,
    fontVariant: ['tabular-nums'],
  },
});
