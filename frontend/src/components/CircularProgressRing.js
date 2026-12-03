import React from 'react';
import { View, StyleSheet } from 'react-native';

/**
 * Saf React Native View tabanlı Dual-Arc dairesel ilerleme halkası.
 * Harici native SVG paketi gerektirmeden Web, iOS ve Android üzerinde pürüzsüz çalışır.
 */
export default function CircularProgressRing({
  size = 116,
  strokeWidth = 9,
  progress = 0, // 0..1 arası
  activeColor = '#16795B',
  trackColor = '#E8ECE8',
  innerBgColor = '#FFFFFF',
  children,
}) {
  const clamped = Math.max(0, Math.min(1, Number(progress) || 0));
  const deg = clamped * 360;
  const half = size / 2;
  const innerSize = size - strokeWidth * 2;

  // Sağ yarım daire (0° -> 180°): başlangıç -135deg tamamen gizli, +45deg tam sağ yarım
  const rightRotation = -135 + Math.min(deg, 180);
  // Sol yarım daire (180° -> 360°): başlangıç -135deg tamamen gizli, +45deg tam sol yarım
  const leftRotation = -135 + Math.max(0, deg - 180);

  return (
    <View style={[styles.container, { width: size, height: size }]}>
      {/* Arka halka (Track) */}
      <View
        style={{
          position: 'absolute',
          width: size,
          height: size,
          borderRadius: half,
          borderWidth: strokeWidth,
          borderColor: trackColor,
        }}
      />

      {/* Sağ yarı dilim maskesi (0° - 180°) */}
      {deg > 0 && (
        <View
          style={{
            position: 'absolute',
            top: 0,
            right: 0,
            width: half,
            height: size,
            overflow: 'hidden',
          }}
        >
          <View
            style={{
              position: 'absolute',
              top: 0,
              right: 0,
              width: size,
              height: size,
              borderRadius: half,
              borderWidth: strokeWidth,
              borderTopColor: activeColor,
              borderRightColor: activeColor,
              borderBottomColor: 'transparent',
              borderLeftColor: 'transparent',
              transform: [{ rotate: `${rightRotation}deg` }],
            }}
          />
        </View>
      )}

      {/* Sol yarı dilim maskesi (180° - 360°) */}
      {deg > 180 && (
        <View
          style={{
            position: 'absolute',
            top: 0,
            left: 0,
            width: half,
            height: size,
            overflow: 'hidden',
          }}
        >
          <View
            style={{
              position: 'absolute',
              top: 0,
              left: 0,
              width: size,
              height: size,
              borderRadius: half,
              borderWidth: strokeWidth,
              borderBottomColor: activeColor,
              borderLeftColor: activeColor,
              borderTopColor: 'transparent',
              borderRightColor: 'transparent',
              transform: [{ rotate: `${leftRotation}deg` }],
            }}
          />
        </View>
      )}

      {/* İç merkez içerik alanı */}
      <View
        style={[
          styles.innerCircle,
          {
            width: innerSize,
            height: innerSize,
            borderRadius: innerSize / 2,
            backgroundColor: innerBgColor,
          },
        ]}
      >
        {children}
      </View>
    </View>
  );
}

const styles = StyleSheet.create({
  container: {
    justifyContent: 'center',
    alignItems: 'center',
  },
  innerCircle: {
    justifyContent: 'center',
    alignItems: 'center',
    paddingHorizontal: 6,
  },
});
