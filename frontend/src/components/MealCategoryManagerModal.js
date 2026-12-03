import React, { useState, useEffect, useCallback } from 'react';
import {
  Modal,
  View,
  Text,
  TextInput,
  Pressable,
  ScrollView,
  StyleSheet,
  ActivityIndicator,
  KeyboardAvoidingView,
  Platform,
} from 'react-native';
import { Feather } from '@expo/vector-icons';
import { useTheme } from '../context/ThemeContext';
import { useToast } from '../context/ToastContext';
import { mealCategoryApi } from '../api/services';
import ConfirmModal from './ConfirmModal';

/**
 * Dinamik Öğün Kategorileri Yönetim Modalı — Editorial Performance
 * - Yeni özel öğün ekleme
 * - Satır içi ad güncelleme
 * - Yukarı / Aşağı oklarıyla sıralama (PUT /api/meal-categories/reorder)
 * - Soft Delete (son aktif kategori korumalı + cross-platform onay modalı)
 */
export default function MealCategoryManagerModal({
  visible,
  onClose,
  todayMeals = [],
  onCategoriesChanged,
}) {
  const { colors } = useTheme();
  const { showToast } = useToast();

  const [categories, setCategories] = useState([]);
  const [loading, setLoading] = useState(false);
  const [busyId, setBusyId] = useState(null);
  const [reordering, setReordering] = useState(false);

  const [newName, setNewName] = useState('');
  const [creating, setCreating] = useState(false);

  const [editingId, setEditingId] = useState(null);
  const [editingName, setEditingName] = useState('');

  const [deleteTarget, setDeleteTarget] = useState(null);
  const [deleting, setDeleting] = useState(false);

  const loadCategories = useCallback(async () => {
    setLoading(true);
    try {
      const list = await mealCategoryApi.getAll();
      setCategories(Array.isArray(list) ? list : []);
    } catch (err) {
      showToast('Öğün kategorileri alınamadı', 'error');
    } finally {
      setLoading(false);
    }
  }, [showToast]);

  useEffect(() => {
    if (visible) {
      loadCategories();
      setEditingId(null);
      setEditingName('');
      setNewName('');
    }
  }, [visible, loadCategories]);

  const notifyParent = async () => {
    if (typeof onCategoriesChanged === 'function') {
      await onCategoriesChanged();
    }
  };

  const handleCreate = async () => {
    const trimmed = newName.trim();
    if (!trimmed) {
      showToast('Öğün adı gerekli', 'warning', 'Lütfen yeni öğün için bir isim girin.');
      return;
    }
    setCreating(true);
    try {
      await mealCategoryApi.create({ name: trimmed });
      setNewName('');
      showToast(`"${trimmed}" eklendi`, 'success');
      await loadCategories();
      await notifyParent();
    } catch (err) {
      showToast(
        'Öğün eklenemedi',
        'error',
        err.response?.data?.message || 'Aynı isimde aktif bir öğün zaten mevcut olabilir.'
      );
    } finally {
      setCreating(false);
    }
  };

  const startEditing = (cat) => {
    setEditingId(cat.id);
    setEditingName(cat.name || '');
  };

  const cancelEditing = () => {
    setEditingId(null);
    setEditingName('');
  };

  const handleSaveRename = async (cat) => {
    const trimmed = editingName.trim();
    if (!trimmed) {
      showToast('Öğün adı boş olamaz', 'warning');
      return;
    }
    if (trimmed === cat.name) {
      cancelEditing();
      return;
    }
    setBusyId(cat.id);
    try {
      await mealCategoryApi.update(cat.id, {
        name: trimmed,
        displayOrder: cat.displayOrder,
      });
      cancelEditing();
      showToast('Öğün adı güncellendi', 'success');
      await loadCategories();
      await notifyParent();
    } catch (err) {
      showToast(
        'Güncelleme başarısız',
        'error',
        err.response?.data?.message || 'Öğün adı değiştirilemedi.'
      );
    } finally {
      setBusyId(null);
    }
  };

  const handleMove = async (index, direction) => {
    const targetIndex = index + direction;
    if (targetIndex < 0 || targetIndex >= categories.length || reordering) return;

    const updated = [...categories];
    const [moved] = updated.splice(index, 1);
    updated.splice(targetIndex, 0, moved);
    setCategories(updated);
    setReordering(true);

    try {
      const orderedIds = updated.map((c) => c.id);
      const serverList = await mealCategoryApi.reorder(orderedIds);
      if (Array.isArray(serverList) && serverList.length > 0) {
        setCategories(serverList);
      }
      await notifyParent();
    } catch (err) {
      showToast('Sıralama kaydedilemedi', 'error');
      await loadCategories();
    } finally {
      setReordering(false);
    }
  };

  const getTodayItemCount = (categoryId) => {
    const found = (todayMeals || []).find((m) => m.mealCategoryId === categoryId);
    return found?.items?.length || 0;
  };

  const requestDelete = (cat) => {
    if (categories.length <= 1) {
      showToast(
        'Son aktif öğün silinemez',
        'warning',
        'Günlük takip için en az bir aktif öğün kategorisi bulunmalıdır.'
      );
      return;
    }
    const todayCount = getTodayItemCount(cat.id);
    setDeleteTarget({ cat, todayCount });
  };

  const confirmDelete = async () => {
    if (!deleteTarget?.cat) return;
    setDeleting(true);
    try {
      const res = await mealCategoryApi.remove(deleteTarget.cat.id);
      showToast(
        `"${deleteTarget.cat.name}" kaldırıldı`,
        'info',
        res?.message || 'Geçmiş kayıtlarınız korundu.'
      );
      setDeleteTarget(null);
      await loadCategories();
      await notifyParent();
    } catch (err) {
      showToast(
        'Öğün kaldırılamadı',
        'error',
        err.response?.data?.message || 'Lütfen tekrar deneyin.'
      );
    } finally {
      setDeleting(false);
    }
  };

  const isOnlyOneActive = categories.length <= 1;

  return (
    <Modal
      visible={Boolean(visible)}
      transparent
      animationType="slide"
      onRequestClose={onClose}
    >
      <KeyboardAvoidingView
        behavior={Platform.OS === 'ios' ? 'padding' : undefined}
        style={styles.backdrop}
      >
        <View
          style={[
            styles.sheet,
            {
              backgroundColor: colors.bg,
              borderColor: colors.border,
            },
          ]}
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
            <View style={{ flex: 1 }}>
              <Text style={[styles.title, { color: colors.textPrimary }]}>
                Öğünleri Düzenle
              </Text>
              <Text style={[styles.subtitle, { color: colors.textSecondary }]}>
                Kendi öğün düzeninizi oluşturun, yeniden adlandırın veya sıralayın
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

          <ScrollView
            contentContainerStyle={styles.body}
            keyboardShouldPersistTaps="handled"
            showsVerticalScrollIndicator={false}
          >
            {/* Yeni Kategori Ekle */}
            <Text style={[styles.sectionLabel, { color: colors.textSubtle }]}>
              YENİ ÖZEL ÖĞÜN EKLE
            </Text>
            <View style={styles.addRow}>
              <TextInput
                style={[
                  styles.addInput,
                  {
                    backgroundColor: colors.surface,
                    borderColor: colors.border,
                    color: colors.textPrimary,
                  },
                ]}
                placeholder="Örn: Antrenman Öncesi, Gece Öğünü..."
                placeholderTextColor={colors.textSubtle}
                value={newName}
                onChangeText={setNewName}
                returnKeyType="done"
                onSubmitEditing={handleCreate}
              />
              <Pressable
                style={({ pressed }) => [
                  styles.addBtn,
                  {
                    backgroundColor: colors.primary,
                    opacity: pressed || creating ? 0.85 : 1,
                  },
                ]}
                onPress={handleCreate}
                disabled={creating}
              >
                {creating ? (
                  <ActivityIndicator size="small" color={colors.primaryOn} />
                ) : (
                  <>
                    <Feather name="plus" size={15} color={colors.primaryOn} />
                    <Text style={[styles.addBtnText, { color: colors.primaryOn }]}>Ekle</Text>
                  </>
                )}
              </Pressable>
            </View>

            {/* Aktif Öğünler Listesi (Tek yüzeye 1px hairline satırlar) */}
            <View style={styles.listHeader}>
              <Text style={[styles.sectionLabel, { color: colors.textSubtle, marginBottom: 0 }]}>
                AKTİF ÖĞÜNLERİNİZ ({categories.length})
              </Text>
              {reordering && (
                <View style={styles.syncRow}>
                  <ActivityIndicator size="small" color={colors.primary} />
                  <Text style={[styles.syncText, { color: colors.primary }]}>Sıralanıyor</Text>
                </View>
              )}
            </View>

            {loading ? (
              <ActivityIndicator color={colors.primary} style={{ marginVertical: 28 }} />
            ) : (
              <View
                style={[
                  styles.listSurface,
                  {
                    backgroundColor: colors.surface,
                    borderColor: colors.border,
                  },
                ]}
              >
                {categories.map((cat, idx) => {
                  const isEditing = editingId === cat.id;
                  const isBusy = busyId === cat.id;
                  const todayCount = getTodayItemCount(cat.id);

                  return (
                    <View
                      key={cat.id}
                      style={[
                        styles.catRow,
                        idx > 0 && {
                          borderTopWidth: 1,
                          borderTopColor: colors.borderSubtle,
                        },
                      ]}
                    >
                      <Text style={[styles.orderIndex, { color: colors.textSubtle }]}>
                        {String(idx + 1).padStart(2, '0')}
                      </Text>

                      <View style={{ flex: 1, minWidth: 0 }}>
                        {isEditing ? (
                          <TextInput
                            style={[
                              styles.inlineInput,
                              {
                                backgroundColor: colors.bg,
                                borderColor: colors.primary,
                                color: colors.textPrimary,
                              },
                            ]}
                            value={editingName}
                            onChangeText={setEditingName}
                            autoFocus
                            returnKeyType="done"
                            onSubmitEditing={() => handleSaveRename(cat)}
                          />
                        ) : (
                          <>
                            <Text
                              style={[styles.catName, { color: colors.textPrimary }]}
                              numberOfLines={1}
                            >
                              {cat.name}
                            </Text>
                            <Text style={[styles.catMeta, { color: colors.textSecondary }]}>
                              {todayCount > 0
                                ? `Bugün ${todayCount} besin kayıtlı`
                                : cat.isDefault
                                ? 'Varsayılan öğün'
                                : 'Özel öğün'}
                            </Text>
                          </>
                        )}
                      </View>

                      <View style={styles.rowActions}>
                        {isEditing ? (
                          <>
                            <Pressable
                              style={[styles.saveActionBtn, { backgroundColor: colors.primary }]}
                              onPress={() => handleSaveRename(cat)}
                              disabled={isBusy}
                            >
                              {isBusy ? (
                                <ActivityIndicator size="small" color={colors.primaryOn} />
                              ) : (
                                <Feather name="check" size={14} color={colors.primaryOn} />
                              )}
                            </Pressable>
                            <Pressable
                              style={styles.bareActionBtn}
                              onPress={cancelEditing}
                              hitSlop={6}
                            >
                              <Feather name="x" size={16} color={colors.textSecondary} />
                            </Pressable>
                          </>
                        ) : (
                          <>
                            <Pressable
                              style={[
                                styles.bareActionBtn,
                                { opacity: idx === 0 || reordering ? 0.25 : 1 },
                              ]}
                              onPress={() => handleMove(idx, -1)}
                              disabled={idx === 0 || reordering}
                              hitSlop={4}
                            >
                              <Feather name="arrow-up" size={15} color={colors.textPrimary} />
                            </Pressable>

                            <Pressable
                              style={[
                                styles.bareActionBtn,
                                {
                                  opacity:
                                    idx === categories.length - 1 || reordering ? 0.25 : 1,
                                },
                              ]}
                              onPress={() => handleMove(idx, 1)}
                              disabled={idx === categories.length - 1 || reordering}
                              hitSlop={4}
                            >
                              <Feather name="arrow-down" size={15} color={colors.textPrimary} />
                            </Pressable>

                            <Pressable
                              style={styles.bareActionBtn}
                              onPress={() => startEditing(cat)}
                              hitSlop={4}
                            >
                              <Feather name="edit-2" size={14} color={colors.primary} />
                            </Pressable>

                            <Pressable
                              style={[
                                styles.bareActionBtn,
                                { opacity: isOnlyOneActive ? 0.28 : 1 },
                              ]}
                              onPress={() => requestDelete(cat)}
                              hitSlop={4}
                            >
                              <Feather
                                name="trash-2"
                                size={14}
                                color={isOnlyOneActive ? colors.textSubtle : colors.danger}
                              />
                            </Pressable>
                          </>
                        )}
                      </View>
                    </View>
                  );
                })}
              </View>
            )}

            {isOnlyOneActive && (
              <View
                style={[
                  styles.hintStrip,
                  {
                    backgroundColor: colors.surface,
                    borderColor: colors.border,
                    borderLeftColor: colors.warning,
                  },
                ]}
              >
                <Feather name="info" size={14} color={colors.warning} />
                <Text style={[styles.hintText, { color: colors.textSecondary }]}>
                  En az 1 aktif öğün kategorisi kalmalıdır; son öğün silinemez.
                </Text>
              </View>
            )}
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
                { backgroundColor: colors.primary, opacity: pressed ? 0.88 : 1 },
              ]}
              onPress={onClose}
            >
              <Text style={[styles.doneBtnText, { color: colors.primaryOn }]}>Tamam</Text>
            </Pressable>
          </View>
        </View>
      </KeyboardAvoidingView>

      <ConfirmModal
        visible={!!deleteTarget}
        title={deleteTarget ? `"${deleteTarget.cat.name}" Kaldırılsın mı?` : ''}
        message={
          deleteTarget?.todayCount > 0
            ? 'Bu öğünde bugüne ait kayıtlar var. Silerseniz geçmiş kayıtlarınız korunur ama öğün listeden kaldırılır. Devam edilsin mi?'
            : 'Bu öğün kategorisi aktif listenizden kaldırılacak, geçmiş günlere ait kayıtlarınız korunacaktır. Devam edilsin mi?'
        }
        confirmText="Evet, Kaldır"
        cancelText="Vazgeç"
        destructive
        loading={deleting}
        onConfirm={confirmDelete}
        onCancel={() => setDeleteTarget(null)}
      />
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
    maxHeight: '88%',
    borderTopLeftRadius: 24,
    borderTopRightRadius: 24,
    borderTopWidth: 1,
    overflow: 'hidden',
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
  title: {
    fontSize: 16,
    fontWeight: '700',
    letterSpacing: -0.2,
  },
  subtitle: {
    fontSize: 12,
    marginTop: 2,
  },
  closeBtn: {
    padding: 4,
  },
  body: {
    padding: 16,
    paddingBottom: 28,
  },
  sectionLabel: {
    fontSize: 10,
    fontWeight: '700',
    letterSpacing: 0.7,
    marginBottom: 8,
  },
  addRow: {
    flexDirection: 'row',
    gap: 8,
    marginBottom: 20,
  },
  addInput: {
    flex: 1,
    minWidth: 0,
    height: 44,
    borderRadius: 12,
    borderWidth: 1,
    paddingHorizontal: 12,
    fontSize: 13,
    fontWeight: '600',
  },
  addBtn: {
    flexDirection: 'row',
    alignItems: 'center',
    justifyContent: 'center',
    paddingHorizontal: 14,
    height: 44,
    borderRadius: 12,
    gap: 5,
  },
  addBtnText: {
    fontSize: 13,
    fontWeight: '700',
  },
  listHeader: {
    flexDirection: 'row',
    alignItems: 'center',
    justifyContent: 'space-between',
    marginBottom: 10,
  },
  syncRow: {
    flexDirection: 'row',
    alignItems: 'center',
    gap: 6,
  },
  syncText: {
    fontSize: 11,
    fontWeight: '700',
  },
  listSurface: {
    borderRadius: 18,
    borderWidth: 1,
    overflow: 'hidden',
  },
  catRow: {
    flexDirection: 'row',
    alignItems: 'center',
    paddingHorizontal: 14,
    paddingVertical: 12,
    gap: 10,
  },
  orderIndex: {
    fontSize: 12,
    fontWeight: '700',
    fontVariant: ['tabular-nums'],
    width: 20,
  },
  catName: {
    fontSize: 14,
    fontWeight: '600',
  },
  catMeta: {
    fontSize: 11,
    marginTop: 2,
  },
  inlineInput: {
    height: 36,
    borderRadius: 8,
    borderWidth: 1.5,
    paddingHorizontal: 10,
    fontSize: 13,
    fontWeight: '600',
  },
  rowActions: {
    flexDirection: 'row',
    alignItems: 'center',
    gap: 6,
  },
  bareActionBtn: {
    width: 28,
    height: 28,
    justifyContent: 'center',
    alignItems: 'center',
  },
  saveActionBtn: {
    width: 30,
    height: 30,
    borderRadius: 8,
    justifyContent: 'center',
    alignItems: 'center',
  },
  hintStrip: {
    flexDirection: 'row',
    alignItems: 'center',
    gap: 8,
    paddingVertical: 10,
    paddingHorizontal: 12,
    borderRadius: 12,
    borderWidth: 1,
    borderLeftWidth: 3,
    marginTop: 12,
  },
  hintText: {
    flex: 1,
    fontSize: 12,
    lineHeight: 17,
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
