import React from 'react';
import { View, Text, StyleSheet } from 'react-native';
import { useTheme } from '../context/ThemeContext';

export default function MacroBar({ totals, targets }) {
  const { colors } = useTheme();

  const macros = [
    {
      id: 'protein',
      label: 'Protein',
      current: totals?.protein ? Math.round(totals.protein) : 0,
      target: targets?.protein ? Math.round(targets.protein) : 120,
      color: colors.protein,
    },
    {
      id: 'carbs',
      label: 'Karbonhidrat',
      current: totals?.carbs ? Math.round(totals.carbs) : 0,
      target: targets?.carbs ? Math.round(targets.carbs) : 220,
      color: colors.carbs,
    },
    {
      id: 'fat',
      label: 'Yağ',
      current: totals?.fat ? Math.round(totals.fat) : 0,
      target: targets?.fat ? Math.round(targets.fat) : 60,
      color: colors.fat,
    },
    {
      id: 'fiber',
      label: 'Diyet Lifi',
      current: totals?.fiber ? Math.round(totals.fiber) : 0,
      target: targets?.fiber ? Math.round(targets.fiber) : 28,
      color: colors.fiber,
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
      ]}
    >
      <View style={styles.headerRow}>
        <Text style={[styles.sectionTitle, { color: colors.textPrimary }]}>
          Makro Besin Dengesi
        </Text>
        <Text style={[styles.sectionSub, { color: colors.textSubtle }]}>Alınan / Hedef</Text>
      </View>

      <View>
        {macros.map((m, idx) => {
          const rawPct = m.target > 0 ? Math.round((m.current / m.target) * 100) : 0;
          const barPct = Math.min(100, Math.max(0, rawPct));
          return (
            <View
              key={m.id}
              style={[
                styles.row,
                idx > 0 && { borderTopWidth: 1, borderTopColor: colors.borderSubtle },
              ]}
            >
              <View style={styles.rowTop}>
                <View style={styles.labelRow}>
                  <View style={[styles.dot6, { backgroundColor: m.color }]} />
                  <Text style={[styles.macroName, { color: colors.textPrimary }]}>
                    {m.label}
                  </Text>
                </View>
                <Text style={[styles.macroValues, { color: colors.textPrimary }]}>
                  {m.current}
                  <Text style={[styles.macroUnit, { color: colors.textSecondary }]}>
                    {' '}
                    / {m.target} g  ·  %{rawPct}
                  </Text>
                </Text>
              </View>

              <View style={[styles.barTrack, { backgroundColor: colors.surfaceMuted }]}>
                <View
                  style={[
                    styles.barFill,
                    {
                      width: `${barPct}%`,
                      backgroundColor: m.color,
                    },
                  ]}
                />
              </View>
            </View>
          );
        })}
      </View>
    </View>
  );
}

const styles = StyleSheet.create({
  card: {
    borderRadius: 18,
    paddingHorizontal: 16,
    paddingVertical: 14,
    marginHorizontal: 16,
    marginVertical: 6,
    borderWidth: 1,
    shadowColor: '#121417',
    shadowOffset: { width: 0, height: 1 },
    shadowOpacity: 0.03,
    shadowRadius: 4,
    elevation: 1,
  },
  headerRow: {
    flexDirection: 'row',
    justifyContent: 'space-between',
    alignItems: 'center',
    marginBottom: 8,
  },
  sectionTitle: {
    fontSize: 15,
    fontWeight: '700',
    letterSpacing: -0.2,
  },
  sectionSub: {
    fontSize: 11,
    fontWeight: '600',
  },
  row: {
    paddingVertical: 10,
  },
  rowTop: {
    flexDirection: 'row',
    justifyContent: 'space-between',
    alignItems: 'center',
    marginBottom: 7,
  },
  labelRow: {
    flexDirection: 'row',
    alignItems: 'center',
    gap: 7,
  },
  dot6: {
    width: 6,
    height: 6,
    borderRadius: 3,
  },
  macroName: {
    fontSize: 13,
    fontWeight: '600',
  },
  macroValues: {
    fontSize: 13,
    fontWeight: '700',
    fontVariant: ['tabular-nums'],
  },
  macroUnit: {
    fontSize: 12,
    fontWeight: '500',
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
});
