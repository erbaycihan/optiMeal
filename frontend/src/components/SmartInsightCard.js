import React from 'react';
import { View, Text, StyleSheet } from 'react-native';
import { Feather } from '@expo/vector-icons';
import { useTheme } from '../context/ThemeContext';

export default function SmartInsightCard({ totals, targets }) {
  const { colors } = useTheme();

  const targetKcal = targets?.kcal ? Math.round(targets.kcal) : 2000;
  const consumedKcal = totals?.kcal ? Math.round(totals.kcal) : 0;
  const targetProtein = targets?.protein ? Math.round(targets.protein) : 120;
  const consumedProtein = totals?.protein ? Math.round(totals.protein) : 0;

  const kcalRatio = targetKcal > 0 ? consumedKcal / targetKcal : 0;
  const proteinDeficit = Math.max(0, targetProtein - consumedProtein);

  let insight = {
    title: 'Güne Başlangıç',
    message: 'Güne dengeli başladın. Hedefine ulaşmak için düzenli öğün kaydını sürdür.',
    icon: 'sun',
    accentColor: colors.primary,
  };

  if (consumedKcal === 0) {
    insight = {
      title: 'Günlük Beslenme Rehberi',
      message:
        'Bugün henüz öğün kaydı bulunmuyor. İlk öğününü ekleyerek makro takibini başlat.',
      icon: 'compass',
      accentColor: colors.primary,
    };
  } else if (kcalRatio > 1.05) {
    insight = {
      title: 'Enerji Dengesi Uyarısı',
      message:
        'Günlük kalori hedefini aştın. Kalan öğünlerde hafif sebze ve su tüketimine odaklan.',
      icon: 'alert-circle',
      accentColor: colors.warning,
    };
  } else if (kcalRatio >= 0.85 && kcalRatio <= 1.05) {
    insight = {
      title: 'Optimal Kalori Dengesi',
      message: 'Günlük enerji hedefini ideal aralıkta tamamlamak üzeresin.',
      icon: 'check-circle',
      accentColor: colors.primary,
    };
  } else if (proteinDeficit > 30 && kcalRatio > 0.5) {
    insight = {
      title: 'Protein Hedefi Odağı',
      message: `Hedef için ${proteinDeficit}g daha proteine ihtiyacın var. Izgara tavuk, balık veya lor peyniri tercih edebilirsin.`,
      icon: 'award',
      accentColor: colors.protein,
    };
  } else if (kcalRatio >= 0.4 && kcalRatio < 0.85) {
    insight = {
      title: 'Dengeli İlerleme',
      message: 'Makro dağılımın planlanan hızda ilerliyor. Gün içi su tüketimini ihmal etme.',
      icon: 'trending-up',
      accentColor: colors.primary,
    };
  }

  return (
    <View
      style={[
        styles.card,
        {
          backgroundColor: colors.surface,
          borderColor: colors.border,
          borderLeftColor: insight.accentColor,
        },
      ]}
    >
      <Feather
        name={insight.icon}
        size={16}
        color={insight.accentColor}
        style={{ marginTop: 1 }}
      />
      <View style={styles.textContainer}>
        <Text style={[styles.title, { color: insight.accentColor }]}>{insight.title}</Text>
        <Text style={[styles.message, { color: colors.textSecondary }]} numberOfLines={2}>
          {insight.message}
        </Text>
      </View>
    </View>
  );
}

const styles = StyleSheet.create({
  card: {
    flexDirection: 'row',
    alignItems: 'flex-start',
    marginHorizontal: 16,
    marginTop: 6,
    marginBottom: 6,
    paddingHorizontal: 14,
    paddingVertical: 12,
    borderRadius: 14,
    borderWidth: 1,
    borderLeftWidth: 3,
    gap: 10,
    shadowColor: '#121417',
    shadowOffset: { width: 0, height: 1 },
    shadowOpacity: 0.03,
    shadowRadius: 4,
    elevation: 1,
  },
  textContainer: {
    flex: 1,
  },
  title: {
    fontSize: 10,
    fontWeight: '700',
    textTransform: 'uppercase',
    letterSpacing: 0.6,
    marginBottom: 3,
  },
  message: {
    fontSize: 12,
    lineHeight: 17,
    fontVariant: ['tabular-nums'],
  },
});
