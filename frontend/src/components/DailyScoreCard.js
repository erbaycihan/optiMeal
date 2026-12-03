import React, { useState } from 'react';
import { View, Text, StyleSheet, Pressable, ActivityIndicator } from 'react-native';
import { Feather } from '@expo/vector-icons';
import { useTheme } from '../context/ThemeContext';
import { getCardElevation } from '../theme/colors';
import CircularProgressRing from './CircularProgressRing';

/**
 * Kompakt Açılır/Kapanır Günlük Beslenme Skoru Kartı (Editorial Performance)
 * - Limit aşımı varsa kapalı satırda dahi kırmızı sol şerit + Uyarı rozeti gösterir.
 * - Açıldığında 4 alt kırılım + Limit Uyarıları + Zengin Koç Tavsiyeleri + Tıklanabilir Besin Önerileri sunar.
 */
export default function DailyScoreCard({ scoreData, loading, onOpenAnalytics, onInspectFood }) {
  const { colors } = useTheme();
  const [expanded, setExpanded] = useState(false);

  if (loading && !scoreData) {
    return (
      <View
        style={[
          styles.card,
          { backgroundColor: colors.surface, borderColor: colors.border, alignItems: 'center', paddingVertical: 16 },
        ]}
      >
        <ActivityIndicator size="small" color={colors.primary} />
      </View>
    );
  }

  if (!scoreData) return null;

  const hasData = Boolean(scoreData.hasData);
  const totalScore = Math.round(scoreData.totalScore || 0);
  const grade = scoreData.grade || (hasData ? 'Geliştirilebilir' : 'Veri Yok');

  const activeColor = !hasData
    ? colors.textSubtle
    : totalScore >= 85
    ? colors.primary
    : totalScore >= 65
    ? colors.carbs
    : totalScore >= 45
    ? colors.fat
    : colors.protein;

  const warnings = Array.isArray(scoreData.warnings) ? scoreData.warnings : [];
  const hasWarnings = warnings.length > 0;

  const coachInsights =
    Array.isArray(scoreData.coachInsights) && scoreData.coachInsights.length > 0
      ? scoreData.coachInsights
      : [
          ...(scoreData.diagnoses || []).slice(0, 2),
          ...(scoreData.actionTips || []).slice(0, 2),
        ].slice(0, 4);

  const quickSuggestions = Array.isArray(scoreData.quickFoodSuggestions)
    ? scoreData.quickFoodSuggestions
    : [];

  const primaryPreview = hasWarnings
    ? warnings[0]
    : (scoreData.diagnoses && scoreData.diagnoses[0]) ||
      coachInsights[0] ||
      'Günlük öğün ve su takibine göre skorlanır.';

  const subMetrics = [
    {
      key: 'calorie',
      label: 'Kalori Uyumu',
      val: Math.round(scoreData.calorieScore || 0),
      max: 30,
      color: colors.primary,
    },
    {
      key: 'macro',
      label: 'Makro Dengesi',
      val: Math.round(scoreData.macroScore || 0),
      max: 30,
      color: colors.protein,
    },
    {
      key: 'quality',
      label: 'Kalite ve Lif',
      val: Math.round(scoreData.qualityAndFiberScore || 0),
      max: 25,
      color: colors.fat,
    },
    {
      key: 'water',
      label: 'Hidrasyon (Su)',
      val: Math.round(scoreData.hydrationScore || 0),
      max: 15,
      color: colors.water,
    },
  ];

  return (
    <View
      style={[
        styles.card,
        {
          backgroundColor: colors.surface,
          borderColor: colors.border,
        },
        hasWarnings && {
          borderLeftWidth: 3,
          borderLeftColor: colors.danger,
        },
        getCardElevation(colors),
      ]}
    >
      {/* Kompakt Kapalı / Başlık Satırı */}
      <Pressable
        style={({ pressed }) => [styles.headerRow, { opacity: pressed ? 0.78 : 1 }]}
        onPress={() => setExpanded((prev) => !prev)}
      >
        <CircularProgressRing
          size={42}
          strokeWidth={4}
          progress={hasData ? totalScore / 100 : 0}
          activeColor={activeColor}
          trackColor={colors.surfaceMuted}
          innerBgColor={colors.surface}
        >
          <Text style={[styles.scoreNum, { color: colors.textPrimary }]}>{totalScore}</Text>
        </CircularProgressRing>

        <View style={styles.headerMid}>
          <View style={styles.titleRow}>
            <Text style={[styles.title, { color: colors.textPrimary }]}>Beslenme Skoru</Text>
            <Text style={[styles.dotSep, { color: colors.textSubtle }]}>•</Text>
            <Text style={[styles.gradeText, { color: activeColor }]}>{grade}</Text>
            {hasWarnings && (
              <View style={[styles.warningBadge, { backgroundColor: colors.dangerLight }]}>
                <Text style={[styles.warningBadgeText, { color: colors.danger }]}>
                  Uyarı ({warnings.length})
                </Text>
              </View>
            )}
          </View>
          <Text
            style={[
              styles.diagnosisPreview,
              {
                color: hasWarnings ? colors.danger : colors.textSecondary,
                fontWeight: hasWarnings ? '600' : '400',
              },
            ]}
            numberOfLines={1}
          >
            {primaryPreview}
          </Text>
        </View>

        <Feather
          name={expanded ? 'chevron-up' : 'chevron-down'}
          size={18}
          color={colors.textSubtle}
        />
      </Pressable>

      {/* Açılır Detay Alanı (Yalnızca 1px hairline ayırıcı ve sol vurgu şeridi) */}
      {expanded && (
        <View style={[styles.expandedBody, { borderTopColor: colors.borderSubtle }]}>
          <View style={styles.barsList}>
            {subMetrics.map((m) => {
              const pct = Math.min(100, Math.max(0, (m.val / m.max) * 100));
              return (
                <View key={m.key} style={styles.barItem}>
                  <View style={styles.barTop}>
                    <Text style={[styles.barLabel, { color: colors.textSecondary }]}>
                      {m.label}
                    </Text>
                    <Text style={[styles.barVal, { color: colors.textPrimary }]}>
                      {m.val} / {m.max}
                    </Text>
                  </View>
                  <View style={[styles.barTrack, { backgroundColor: colors.surfaceMuted }]}>
                    <View
                      style={[styles.barFill, { width: `${pct}%`, backgroundColor: m.color }]}
                    />
                  </View>
                </View>
              );
            })}
          </View>

          {/* 1. Belirgin Limit Uyarıları */}
          {hasWarnings && (
            <View style={[styles.sectionWrap, { borderTopColor: colors.borderSubtle }]}>
              <View style={styles.sectionHeaderRow}>
                <Feather name="alert-triangle" size={13} color={colors.danger} />
                <Text style={[styles.sectionHeading, { color: colors.danger }]}>
                  Limit Uyarıları
                </Text>
              </View>
              <View style={[styles.warningAccentBlock, { borderLeftColor: colors.danger }]}>
                {warnings.map((w, idx) => (
                  <Text key={`w-${idx}`} style={[styles.warningItemText, { color: colors.textPrimary }]}>
                    {w}
                  </Text>
                ))}
              </View>
            </View>
          )}

          {/* 2. Günlük Analiz & Zengin Koç Tavsiyeleri */}
          {coachInsights.length > 0 && (
            <View style={[styles.sectionWrap, { borderTopColor: colors.borderSubtle }]}>
              <View style={styles.sectionHeaderRow}>
                <Feather name="compass" size={13} color={colors.primary} />
                <Text style={[styles.sectionHeading, { color: colors.textPrimary }]}>
                  Günlük Analiz ve Koç Tavsiyeleri
                </Text>
              </View>
              <View style={styles.insightsList}>
                {coachInsights.map((text, idx) => {
                  const isPositive = String(text).startsWith('Güçlü yön');
                  const isWater = String(text).toLowerCase().includes('su hedef');
                  const iconName = isPositive
                    ? 'check-circle'
                    : isWater
                    ? 'droplet'
                    : 'chevron-right';
                  const iconColor = isPositive
                    ? colors.primary
                    : isWater
                    ? colors.water
                    : colors.textSecondary;
                  return (
                    <View key={`ci-${idx}`} style={styles.insightLine}>
                      <Feather name={iconName} size={13} color={iconColor} style={styles.insightIcon} />
                      <Text
                        style={[
                          styles.tipText,
                          { color: isPositive ? colors.textPrimary : colors.textSecondary },
                        ]}
                      >
                        {text}
                      </Text>
                    </View>
                  );
                })}
              </View>
            </View>
          )}

          {/* 3. Bugüne Özel Güvenli Hızlı Besin Önerileri (Salt-Okunur İncelemeye Bağlı) */}
          {quickSuggestions.length > 0 && (
            <View style={[styles.sectionWrap, { borderTopColor: colors.borderSubtle }]}>
              <View style={styles.sectionHeaderRow}>
                <Feather name="zap" size={13} color={colors.primary} />
                <Text style={[styles.sectionHeading, { color: colors.textPrimary }]}>
                  Bugüne Özel Besin Önerileri
                </Text>
              </View>
              <View style={styles.chipsWrap}>
                {quickSuggestions.map((sug, idx) => (
                  <Pressable
                    key={`sug-${sug.foodId || idx}`}
                    style={({ pressed }) => [
                      styles.foodChip,
                      {
                        backgroundColor: colors.bg,
                        borderColor: colors.border,
                        opacity: pressed ? 0.72 : 1,
                      },
                    ]}
                    onPress={() => onInspectFood && onInspectFood(sug)}
                  >
                    <Text style={[styles.foodChipText, { color: colors.textPrimary }]} numberOfLines={2}>
                      <Text style={{ fontWeight: '700' }}>{sug.foodName}</Text>
                      {sug.highlight ? (
                        <Text style={{ color: colors.textSecondary }}>{` • ${sug.highlight}`}</Text>
                      ) : null}
                    </Text>
                    <Feather name="arrow-up-right" size={13} color={colors.primary} />
                  </Pressable>
                ))}
              </View>
            </View>
          )}

          {onOpenAnalytics && (
            <Pressable
              style={({ pressed }) => [styles.footerLink, { opacity: pressed ? 0.7 : 1 }]}
              onPress={onOpenAnalytics}
            >
              <Text style={[styles.footerLinkText, { color: colors.primary }]}>
                7 Günlük Analiz ve Telafi Modunu Aç
              </Text>
              <Feather name="arrow-right" size={14} color={colors.primary} />
            </Pressable>
          )}
        </View>
      )}
    </View>
  );
}

const styles = StyleSheet.create({
  card: {
    borderRadius: 18,
    marginHorizontal: 16,
    marginBottom: 10,
    borderWidth: 1,
    overflow: 'hidden',
  },
  headerRow: {
    flexDirection: 'row',
    alignItems: 'center',
    paddingHorizontal: 14,
    paddingVertical: 12,
    gap: 12,
  },
  scoreNum: {
    fontSize: 13,
    fontWeight: '700',
    fontVariant: ['tabular-nums'],
  },
  headerMid: {
    flex: 1,
    minWidth: 0,
  },
  titleRow: {
    flexDirection: 'row',
    alignItems: 'center',
    flexWrap: 'wrap',
    gap: 6,
  },
  title: {
    fontSize: 14,
    fontWeight: '700',
    letterSpacing: -0.2,
  },
  dotSep: {
    fontSize: 12,
  },
  gradeText: {
    fontSize: 12,
    fontWeight: '600',
  },
  warningBadge: {
    paddingHorizontal: 7,
    paddingVertical: 2,
    borderRadius: 999,
  },
  warningBadgeText: {
    fontSize: 10.5,
    fontWeight: '700',
    fontVariant: ['tabular-nums'],
  },
  diagnosisPreview: {
    fontSize: 12,
    marginTop: 2,
  },
  expandedBody: {
    borderTopWidth: 1,
    paddingHorizontal: 16,
    paddingTop: 14,
    paddingBottom: 14,
  },
  barsList: {
    gap: 10,
  },
  barItem: {},
  barTop: {
    flexDirection: 'row',
    justifyContent: 'space-between',
    marginBottom: 5,
  },
  barLabel: {
    fontSize: 12,
    fontWeight: '500',
  },
  barVal: {
    fontSize: 12,
    fontWeight: '700',
    fontVariant: ['tabular-nums'],
  },
  barTrack: {
    height: 4,
    borderRadius: 2,
    overflow: 'hidden',
  },
  barFill: {
    height: '100%',
    borderRadius: 2,
  },
  sectionWrap: {
    marginTop: 14,
    paddingTop: 12,
    borderTopWidth: 1,
    gap: 8,
  },
  sectionHeaderRow: {
    flexDirection: 'row',
    alignItems: 'center',
    gap: 6,
  },
  sectionHeading: {
    fontSize: 12,
    fontWeight: '700',
    letterSpacing: -0.1,
  },
  warningAccentBlock: {
    borderLeftWidth: 3,
    paddingLeft: 10,
    gap: 6,
  },
  warningItemText: {
    fontSize: 12,
    fontWeight: '600',
    lineHeight: 17,
  },
  insightsList: {
    gap: 7,
  },
  insightLine: {
    flexDirection: 'row',
    alignItems: 'flex-start',
    gap: 7,
  },
  insightIcon: {
    marginTop: 2,
  },
  tipText: {
    flex: 1,
    fontSize: 12,
    lineHeight: 17,
  },
  chipsWrap: {
    flexDirection: 'row',
    flexWrap: 'wrap',
    gap: 7,
  },
  foodChip: {
    flexDirection: 'row',
    alignItems: 'center',
    gap: 6,
    paddingHorizontal: 10,
    paddingVertical: 7,
    borderRadius: 10,
    borderWidth: 1,
    maxWidth: '100%',
  },
  foodChipText: {
    fontSize: 11.5,
    lineHeight: 15,
    flexShrink: 1,
  },
  footerLink: {
    flexDirection: 'row',
    alignItems: 'center',
    justifyContent: 'flex-end',
    gap: 5,
    marginTop: 14,
  },
  footerLinkText: {
    fontSize: 12,
    fontWeight: '700',
  },
});
