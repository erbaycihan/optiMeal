import React from 'react';
import {
  Modal,
  View,
  Text,
  StyleSheet,
  ScrollView,
  Pressable,
  Platform,
} from 'react-native';
import { Feather } from '@expo/vector-icons';
import { useTheme } from '../context/ThemeContext';
import { getCardElevation } from '../theme/colors';
import { calculateMicroScore, formatMicroAmount } from '../utils/nutritionUtils';

export default function MicroNutrientModal({
  visible,
  onClose,
  totals,
  targets,
  micronutrients = null,
  gender = null,
}) {
  const { colors } = useTheme();
  const {
    overallScore,
    vitamins,
    mineralsAndFiber,
    optimalCount,
    lowCount,
    sodiumItem,
  } = calculateMicroScore(totals, targets, micronutrients, gender);

  const getStatus = (item) => {
    if (item.upperLimit) {
      if (item.pct > 100) return { label: 'Üst Sınır Aşıldı', color: colors.danger };
      if (item.pct >= 85) return { label: 'Sınıra Yakın', color: colors.warning };
      return { label: 'Sınır İçi', color: colors.primary };
    }
    if (item.pct >= 85) return { label: 'Optimal', color: colors.primary };
    if (item.pct >= 50) return { label: 'Dengeli', color: colors.carbs };
    return { label: 'Düşük', color: colors.warning };
  };

  const renderGroup = (title, list) => (
    <View style={styles.groupBlock}>
      <Text style={[styles.groupEyebrow, { color: colors.textSubtle }]}>{title}</Text>
      <View
        style={[
          styles.listSurface,
          {
            backgroundColor: colors.surface,
            borderColor: colors.border,
          },
        ]}
      >
        {list.map((item, idx) => {
          const status = getStatus(item);
          const formattedCurrent = formatMicroAmount(item.current, item.code);
          const formattedTarget = formatMicroAmount(item.target, item.code);
          return (
            <View
              key={item.id}
              style={[
                styles.nutrientRow,
                idx > 0 && {
                  borderTopWidth: 1,
                  borderTopColor: colors.borderSubtle,
                },
              ]}
            >
              <View style={styles.nutrientInfo}>
                <View style={styles.titleWithStatus}>
                  <Text style={[styles.nutrientName, { color: colors.textPrimary }]} numberOfLines={1}>
                    {item.name}
                  </Text>
                  <View style={styles.statusInline}>
                    <View style={[styles.dot6, { backgroundColor: status.color }]} />
                    <Text style={[styles.statusText, { color: status.color }]} numberOfLines={1}>
                      {status.label}
                    </Text>
                  </View>
                </View>

                <Text style={[styles.nutrientVal, { color: colors.textSecondary }]} numberOfLines={1}>
                  {formattedCurrent} / {formattedTarget} {item.unit}
                  {item.upperLimit ? ' (üst sınır)' : ''}
                </Text>
              </View>

              <View style={styles.progressContainer}>
                <Text
                  style={[
                    styles.pctText,
                    { color: item.upperLimit && item.pct > 100 ? colors.danger : colors.textPrimary },
                  ]}
                >
                  %{item.pct}
                </Text>
                <View style={[styles.barTrack, { backgroundColor: colors.surfaceMuted }]}>
                  <View
                    style={[
                      styles.barFill,
                      {
                        width: `${Math.min(100, Math.max(0, item.pct))}%`,
                        backgroundColor: status.color,
                      },
                    ]}
                  />
                </View>
              </View>
            </View>
          );
        })}
      </View>
    </View>
  );

  const summaryLine =
    sodiumItem && sodiumItem.pct > 100
      ? `${optimalCount}/12 besin hedefe yakın • ${lowCount} düşük • Sodyum üst sınırı aşıldı`
      : `${optimalCount}/12 faydalı mikro besin hedefe yakın • ${lowCount} kalemde destek gerekiyor`;

  return (
    <Modal
      visible={Boolean(visible)}
      transparent
      animationType="fade"
      onRequestClose={onClose}
    >
      <Pressable style={styles.backdrop} onPress={onClose}>
        <Pressable
          style={[
            styles.sheet,
            {
              backgroundColor: colors.bg,
              borderColor: colors.border,
            },
          ]}
          onPress={(e) => e.stopPropagation()}
        >
          {/* Header */}
          <View
            style={[
              styles.header,
              {
                backgroundColor: colors.surface,
                borderBottomColor: colors.border,
              },
            ]}
          >
            <View style={{ flex: 1, minWidth: 0 }}>
              <Text style={[styles.headerTitle, { color: colors.textPrimary }]}>
                Mikro Besin ve Lif (RDA)
              </Text>
              <Text style={[styles.headerSub, { color: colors.textSecondary }]}>
                12 vitamin &amp; mineral ile günlük lif analizi
              </Text>
            </View>
            <Pressable
              style={({ pressed }) => [styles.closeBtn, { opacity: pressed ? 0.6 : 1 }]}
              onPress={onClose}
              hitSlop={10}
            >
              <Feather name="x" size={20} color={colors.textPrimary} />
            </Pressable>
          </View>

          <ScrollView contentContainerStyle={styles.body} showsVerticalScrollIndicator={false}>
            {/* Tema Uyumlu Genel Skor Bloğu */}
            <View
              style={[
                styles.heroScore,
                {
                  backgroundColor: colors.surface,
                  borderColor: colors.border,
                },
                getCardElevation(colors),
              ]}
            >
              <Text style={[styles.scoreNumber, { color: colors.primary }]}>
                %{overallScore}
              </Text>
              <View style={{ flex: 1, minWidth: 0 }}>
                <Text style={[styles.scoreTitle, { color: colors.textPrimary }]}>
                  {overallScore >= 80
                    ? 'Yüksek Mikro Besin Yoğunluğu'
                    : overallScore >= 50
                    ? 'Dengeli Mikro Besin Seviyesi'
                    : 'Mikro Besin Çeşitliliği Artırılabilir'}
                </Text>
                <Text style={[styles.scoreDesc, { color: colors.textSecondary }]}>
                  {summaryLine}
                </Text>
              </View>
            </View>

            {renderGroup('VİTAMİNLER (6)', vitamins)}
            {renderGroup('MİNERALLER VE LİF (7)', mineralsAndFiber)}
          </ScrollView>

          <View
            style={[
              styles.footer,
              {
                backgroundColor: colors.surface,
                borderTopColor: colors.border,
              },
            ]}
          >
            <Pressable
              style={({ pressed }) => [
                styles.doneBtn,
                {
                  backgroundColor: colors.primary,
                  opacity: pressed ? 0.88 : 1,
                },
              ]}
              onPress={onClose}
            >
              <Text style={[styles.doneBtnText, { color: colors.primaryOn }]}>Kapat</Text>
            </Pressable>
          </View>
        </Pressable>
      </Pressable>
    </Modal>
  );
}

const styles = StyleSheet.create({
  backdrop: {
    flex: 1,
    backgroundColor: 'rgba(18, 20, 23, 0.56)',
    justifyContent: 'flex-end',
    alignItems: 'center',
  },
  sheet: {
    width: '100%',
    maxWidth: Platform.OS === 'web' ? 460 : '100%',
    alignSelf: 'center',
    borderTopLeftRadius: 24,
    borderTopRightRadius: 24,
    maxHeight: '88%',
    borderTopWidth: 1,
    overflow: 'hidden',
  },
  groupBlock: {
    marginBottom: 14,
  },
  groupEyebrow: {
    fontSize: 10,
    fontWeight: '700',
    letterSpacing: 0.7,
    marginBottom: 6,
    paddingHorizontal: 4,
  },
  header: {
    flexDirection: 'row',
    alignItems: 'center',
    justifyContent: 'space-between',
    paddingHorizontal: 18,
    paddingVertical: 15,
    borderBottomWidth: 1,
    gap: 12,
  },
  headerTitle: {
    fontSize: 16,
    fontWeight: '700',
    letterSpacing: -0.2,
  },
  headerSub: {
    fontSize: 12,
    marginTop: 2,
  },
  closeBtn: {
    padding: 4,
  },
  body: {
    padding: 16,
    paddingBottom: 24,
  },
  heroScore: {
    flexDirection: 'row',
    alignItems: 'center',
    padding: 16,
    borderRadius: 18,
    borderWidth: 1,
    gap: 14,
    marginBottom: 14,
  },
  scoreNumber: {
    fontSize: 30,
    fontWeight: '700',
    letterSpacing: -0.8,
    fontVariant: ['tabular-nums'],
  },
  scoreTitle: {
    fontSize: 13,
    fontWeight: '700',
  },
  scoreDesc: {
    fontSize: 11,
    marginTop: 3,
    lineHeight: 16,
  },
  listSurface: {
    borderRadius: 18,
    borderWidth: 1,
    overflow: 'hidden',
  },
  nutrientRow: {
    flexDirection: 'row',
    justifyContent: 'space-between',
    alignItems: 'center',
    paddingHorizontal: 14,
    paddingVertical: 12,
  },
  nutrientInfo: {
    flex: 1,
    minWidth: 0,
    marginRight: 12,
  },
  titleWithStatus: {
    flexDirection: 'row',
    alignItems: 'center',
    flexWrap: 'wrap',
    gap: 6,
    marginBottom: 3,
  },
  nutrientName: {
    fontSize: 13,
    fontWeight: '600',
    flexShrink: 1,
  },
  statusInline: {
    flexDirection: 'row',
    alignItems: 'center',
    gap: 4,
  },
  dot6: {
    width: 6,
    height: 6,
    borderRadius: 3,
  },
  statusText: {
    fontSize: 11,
    fontWeight: '600',
  },
  nutrientVal: {
    fontSize: 12,
    fontVariant: ['tabular-nums'],
  },
  progressContainer: {
    width: 88,
    alignItems: 'flex-end',
  },
  pctText: {
    fontSize: 12,
    fontWeight: '700',
    marginBottom: 5,
    fontVariant: ['tabular-nums'],
  },
  barTrack: {
    width: '100%',
    height: 4,
    borderRadius: 2,
    overflow: 'hidden',
  },
  barFill: {
    height: '100%',
    borderRadius: 2,
  },
  footer: {
    padding: 14,
    borderTopWidth: 1,
  },
  doneBtn: {
    height: 46,
    borderRadius: 12,
    justifyContent: 'center',
    alignItems: 'center',
  },
  doneBtnText: {
    fontSize: 14,
    fontWeight: '700',
  },
});
