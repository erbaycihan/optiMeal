import React from 'react';
import { View, Text, StyleSheet, Pressable, ActivityIndicator } from 'react-native';
import { Feather } from '@expo/vector-icons';
import { useTheme } from '../context/ThemeContext';
import { getCardElevation } from '../theme/colors';

/**
 * Dinamik Öğün Kartı
 * - Kutu içinde kutu yok, pastel ikon kutusu yok; ekli besinler ince 1px hairline ayırıcılarla tıklanabilir satırlar halinde dizilir.
 * - Satıra veya kalem ikonuna dokunulunca besin düzenleme modalı açılır.
 */
export default function MealSection({
  meal,
  onAddFood,
  onEditItem,
  onDeleteItem,
  onCopyYesterday,
  copying,
}) {
  const { colors } = useTheme();

  const displayName = meal.categoryName || meal.title || 'Öğün';
  const isArchived = meal.isActive === false;

  const totalKcal = Math.round(meal.totalKcal || 0);
  const p = Math.round(meal.totalProtein || 0);
  const c = Math.round(meal.totalCarbs || 0);
  const f = Math.round(meal.totalFat || 0);
  const items = meal.items || [];

  return (
    <View
      style={[
        styles.card,
        {
          backgroundColor: colors.surface,
          borderColor: colors.border,
          opacity: isArchived ? 0.85 : 1,
        },
        getCardElevation(colors),
      ]}
    >
      {/* Kart Başlığı */}
      <View style={styles.header}>
        <View style={styles.headerLeft}>
          <View style={styles.titleLine}>
            <Text style={[styles.mealTitle, { color: colors.textPrimary }]} numberOfLines={1}>
              {displayName}
            </Text>
            {isArchived && (
              <Text style={[styles.archivedText, { color: colors.textSubtle }]}>• Arşiv</Text>
            )}
          </View>
          <Text style={[styles.macroSummary, { color: colors.textSecondary }]}>
            {totalKcal > 0
              ? `${totalKcal} kcal  •  P ${p}g  •  K ${c}g  •  Y ${f}g`
              : '0 kcal'}
          </Text>
        </View>

        {!isArchived && (
          <View style={styles.headerActions}>
            <Pressable
              style={({ pressed }) => [
                styles.iconAction,
                { opacity: pressed || copying ? 0.5 : 1 },
              ]}
              onPress={() => onCopyYesterday && onCopyYesterday(meal)}
              disabled={copying}
              hitSlop={8}
            >
              {copying ? (
                <ActivityIndicator size="small" color={colors.primary} />
              ) : (
                <Feather name="copy" size={15} color={colors.textSubtle} />
              )}
            </Pressable>

            <Pressable
              style={({ pressed }) => [
                styles.addCircleBtn,
                {
                  backgroundColor: colors.primary,
                  opacity: pressed ? 0.82 : 1,
                },
              ]}
              onPress={() => onAddFood && onAddFood(meal)}
              hitSlop={6}
            >
              <Feather name="plus" size={17} color={colors.primaryOn} />
            </Pressable>
          </View>
        )}
      </View>

      {/* Ekli Besinler (İnce 1px hairline ayırıcılı tıklanabilir düz satırlar) */}
      {items.length === 0 ? (
        !isArchived ? (
          <Pressable
            style={({ pressed }) => [
              styles.emptyLine,
              {
                borderTopColor: colors.borderSubtle,
                opacity: pressed ? 0.65 : 1,
              },
            ]}
            onPress={() => onAddFood && onAddFood(meal)}
          >
            <Text style={[styles.emptyText, { color: colors.textSubtle }]}>
              Henüz besin eklenmedi
            </Text>
            <Text style={[styles.emptyAddHint, { color: colors.primary }]}>+ Ekle</Text>
          </Pressable>
        ) : null
      ) : (
        <View style={[styles.itemsList, { borderTopColor: colors.borderSubtle }]}>
          {items.map((item, idx) => (
            <View
              key={item.id}
              style={[
                styles.itemRow,
                idx > 0 && {
                  borderTopWidth: 1,
                  borderTopColor: colors.borderSubtle,
                },
              ]}
            >
              <Pressable
                style={({ pressed }) => [styles.itemLeftTap, { opacity: pressed ? 0.7 : 1 }]}
                onPress={() => onEditItem && onEditItem(item, meal)}
                accessibilityLabel={`${item.foodName} düzenle`}
              >
                <Text style={[styles.foodName, { color: colors.textPrimary }]} numberOfLines={2}>
                  {item.foodName}
                </Text>
                <Text style={[styles.foodMeta, { color: colors.textSecondary }]} numberOfLines={1}>
                  {item.portionDescription} • P {Math.round(item.calculatedProtein || 0)}g • K{' '}
                  {Math.round(item.calculatedCarbs || 0)}g • Y {Math.round(item.calculatedFat || 0)}g
                </Text>
              </Pressable>

              <View style={styles.itemRight}>
                <Pressable
                  style={({ pressed }) => [{ opacity: pressed ? 0.65 : 1 }]}
                  onPress={() => onEditItem && onEditItem(item, meal)}
                >
                  <Text style={[styles.itemKcal, { color: colors.textPrimary }]}>
                    {Math.round(item.calculatedKcal || 0)}
                    <Text style={[styles.itemUnit, { color: colors.textSubtle }]}> kcal</Text>
                  </Text>
                </Pressable>
                <Pressable
                  style={({ pressed }) => [styles.actionBtn, { opacity: pressed ? 0.55 : 1 }]}
                  onPress={() => onEditItem && onEditItem(item, meal)}
                  hitSlop={6}
                  accessibilityLabel={`${item.foodName} düzenle`}
                >
                  <Feather name="edit-2" size={13} color={colors.textSubtle} />
                </Pressable>
                <Pressable
                  style={({ pressed }) => [styles.actionBtn, { opacity: pressed ? 0.55 : 1 }]}
                  onPress={() => onDeleteItem && onDeleteItem(item.id)}
                  hitSlop={8}
                  accessibilityLabel={`${item.foodName} sil`}
                >
                  <Feather name="x" size={15} color={colors.textSubtle} />
                </Pressable>
              </View>
            </View>
          ))}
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
  header: {
    flexDirection: 'row',
    alignItems: 'center',
    justifyContent: 'space-between',
    paddingHorizontal: 16,
    paddingVertical: 14,
    gap: 10,
  },
  headerLeft: {
    flex: 1,
    minWidth: 0,
  },
  titleLine: {
    flexDirection: 'row',
    alignItems: 'center',
    gap: 6,
  },
  mealTitle: {
    fontSize: 15,
    fontWeight: '700',
    letterSpacing: -0.2,
    flexShrink: 1,
  },
  archivedText: {
    fontSize: 11,
    fontWeight: '600',
  },
  macroSummary: {
    fontSize: 12,
    fontWeight: '500',
    marginTop: 2,
    fontVariant: ['tabular-nums'],
  },
  headerActions: {
    flexDirection: 'row',
    alignItems: 'center',
    gap: 10,
  },
  iconAction: {
    padding: 4,
  },
  addCircleBtn: {
    width: 32,
    height: 32,
    borderRadius: 16,
    justifyContent: 'center',
    alignItems: 'center',
  },
  emptyLine: {
    flexDirection: 'row',
    alignItems: 'center',
    justifyContent: 'space-between',
    borderTopWidth: 1,
    paddingHorizontal: 16,
    paddingVertical: 11,
  },
  emptyText: {
    fontSize: 12,
    fontWeight: '500',
  },
  emptyAddHint: {
    fontSize: 12,
    fontWeight: '600',
  },
  itemsList: {
    borderTopWidth: 1,
    paddingHorizontal: 16,
  },
  itemRow: {
    flexDirection: 'row',
    alignItems: 'center',
    justifyContent: 'space-between',
    paddingVertical: 11,
    gap: 10,
  },
  itemLeftTap: {
    flex: 1,
    minWidth: 0,
  },
  foodName: {
    fontSize: 14,
    fontWeight: '600',
    lineHeight: 19,
  },
  foodMeta: {
    fontSize: 12,
    marginTop: 2,
    fontVariant: ['tabular-nums'],
  },
  itemRight: {
    flexDirection: 'row',
    alignItems: 'center',
    gap: 6,
  },
  itemKcal: {
    fontSize: 14,
    fontWeight: '700',
    fontVariant: ['tabular-nums'],
    marginRight: 2,
  },
  itemUnit: {
    fontSize: 11,
    fontWeight: '500',
  },
  actionBtn: {
    padding: 4,
  },
});
