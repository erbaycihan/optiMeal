import React from 'react';
import {
  Modal,
  View,
  Text,
  Pressable,
  StyleSheet,
  ActivityIndicator,
} from 'react-native';
import { Feather } from '@expo/vector-icons';
import { useTheme } from '../context/ThemeContext';

/**
 * Web, iOS ve Android üzerinde birebir tutarlı çalışan cross-platform onay modalı.
 * Editorial Performance tasarım sistemi.
 */
export default function ConfirmModal({
  visible,
  title,
  message,
  confirmText = 'Onayla',
  cancelText = 'Vazgeç',
  destructive = false,
  loading = false,
  onConfirm,
  onCancel,
}) {
  const { colors } = useTheme();
  const confirmForeground = destructive ? '#FFFFFF' : colors.primaryOn;

  return (
    <Modal
      visible={Boolean(visible)}
      transparent
      animationType="fade"
      onRequestClose={() => {
        if (!loading && onCancel) onCancel();
      }}
    >
      <View style={styles.backdrop}>
        <View
          style={[
            styles.dialog,
            {
              backgroundColor: colors.surface,
              borderColor: colors.border,
            },
          ]}
        >
          <View style={styles.titleRow}>
            <Feather
              name={destructive ? 'alert-triangle' : 'help-circle'}
              size={18}
              color={destructive ? colors.danger : colors.primary}
            />
            <Text style={[styles.title, { color: colors.textPrimary }]}>{title}</Text>
          </View>

          {message ? (
            <Text style={[styles.message, { color: colors.textSecondary }]}>{message}</Text>
          ) : null}

          <View style={styles.actions}>
            <Pressable
              style={({ pressed }) => [
                styles.btn,
                styles.cancelBtn,
                {
                  backgroundColor: colors.bg,
                  borderColor: colors.border,
                  opacity: pressed ? 0.78 : 1,
                },
              ]}
              onPress={onCancel}
              disabled={loading}
            >
              <Text style={[styles.cancelText, { color: colors.textPrimary }]}>
                {cancelText}
              </Text>
            </Pressable>

            <Pressable
              style={({ pressed }) => [
                styles.btn,
                {
                  backgroundColor: destructive ? colors.danger : colors.primary,
                  opacity: pressed || loading ? 0.85 : 1,
                },
              ]}
              onPress={onConfirm}
              disabled={loading}
            >
              {loading ? (
                <ActivityIndicator size="small" color={confirmForeground} />
              ) : (
                <Text style={[styles.confirmText, { color: confirmForeground }]}>
                  {confirmText}
                </Text>
              )}
            </Pressable>
          </View>
        </View>
      </View>
    </Modal>
  );
}

const styles = StyleSheet.create({
  backdrop: {
    flex: 1,
    backgroundColor: 'rgba(18, 20, 23, 0.58)',
    justifyContent: 'center',
    alignItems: 'center',
    padding: 20,
  },
  dialog: {
    width: '100%',
    maxWidth: 380,
    alignSelf: 'center',
    overflow: 'hidden',
    borderRadius: 20,
    padding: 20,
    borderWidth: 1,
    shadowColor: '#121417',
    shadowOffset: { width: 0, height: 8 },
    shadowOpacity: 0.14,
    shadowRadius: 20,
    elevation: 10,
  },
  titleRow: {
    flexDirection: 'row',
    alignItems: 'center',
    gap: 10,
  },
  title: {
    flex: 1,
    fontSize: 16,
    fontWeight: '700',
    letterSpacing: -0.2,
  },
  message: {
    fontSize: 13,
    lineHeight: 19,
    marginTop: 10,
  },
  actions: {
    flexDirection: 'row',
    gap: 10,
    marginTop: 20,
    width: '100%',
  },
  btn: {
    flex: 1,
    height: 44,
    borderRadius: 12,
    justifyContent: 'center',
    alignItems: 'center',
  },
  cancelBtn: {
    borderWidth: 1,
  },
  cancelText: {
    fontSize: 13,
    fontWeight: '600',
  },
  confirmText: {
    fontSize: 13,
    fontWeight: '700',
  },
});
