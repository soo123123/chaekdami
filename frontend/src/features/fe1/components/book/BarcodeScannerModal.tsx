import { CameraView, useCameraPermissions } from 'expo-camera';
import { useEffect, useRef } from 'react';
import { Linking, Modal, Pressable, StyleSheet, Text, View } from 'react-native';
import { colors, radius, spacing } from '../../constants/theme';

type Props = {
  visible: boolean;
  onClose: () => void;
  /** 읽은 ISBN(숫자 13자리) */
  onScanned: (isbn: string) => void;
};

/** 책 뒷면 바코드(ISBN-13, 978·979로 시작)만 받는다. 가격 바코드(부가기호)는 무시한다. */
function isIsbn13(data: string) {
  return /^97[89]\d{10}$/.test(data);
}

/** 바코드 스캔 검색 (TODO-11). 읽으면 ISBN을 넘기고 닫는다. */
export function BarcodeScannerModal({ visible, onClose, onScanned }: Props) {
  const [permission, requestPermission] = useCameraPermissions();
  // 같은 바코드가 연속으로 읽혀도 한 번만 처리한다
  const handledRef = useRef(false);

  useEffect(() => {
    if (visible) handledRef.current = false;
  }, [visible]);

  const handleScanned = ({ data }: { data: string }) => {
    if (handledRef.current || !isIsbn13(data)) return;
    handledRef.current = true;
    onScanned(data);
  };

  const renderBody = () => {
    if (!permission) return null;
    if (!permission.granted) {
      return (
        <View style={styles.center}>
          <Text style={styles.message}>바코드를 읽으려면 카메라 권한이 필요해요.</Text>
          {permission.canAskAgain ? (
            <Pressable accessibilityRole="button" style={styles.button} onPress={() => void requestPermission()}>
              <Text style={styles.buttonText}>카메라 허용하기</Text>
            </Pressable>
          ) : (
            <Pressable accessibilityRole="button" style={styles.button} onPress={() => void Linking.openSettings()}>
              <Text style={styles.buttonText}>설정에서 허용하기</Text>
            </Pressable>
          )}
        </View>
      );
    }
    return (
      <>
        <CameraView
          style={StyleSheet.absoluteFill}
          facing="back"
          barcodeScannerSettings={{ barcodeTypes: ['ean13'] }}
          onBarcodeScanned={handleScanned}
        />
        <View pointerEvents="none" style={styles.center}>
          <View style={styles.frame} />
          <Text style={styles.guide}>책 뒷면의 바코드(978로 시작)를 네모 안에 맞춰주세요</Text>
        </View>
      </>
    );
  };

  return (
    <Modal visible={visible} animationType="slide" onRequestClose={onClose} presentationStyle="fullScreen">
      <View style={styles.container}>
        {visible ? renderBody() : null}
        <Pressable accessibilityRole="button" accessibilityLabel="스캔 닫기" style={styles.close} onPress={onClose}>
          <Text style={styles.closeText}>닫기</Text>
        </Pressable>
      </View>
    </Modal>
  );
}

const styles = StyleSheet.create({
  container: { flex: 1, backgroundColor: '#000' },
  center: { position: 'absolute', top: 0, left: 0, right: 0, bottom: 0,alignItems: 'center', justifyContent: 'center', gap: spacing.md, padding: spacing.lg },
  frame: { width: 280, height: 140, borderWidth: 2, borderColor: colors.onPrimary, borderRadius: radius.input },
  guide: { color: colors.onPrimary, fontSize: 14, textAlign: 'center' },
  message: { color: colors.onPrimary, fontSize: 15, textAlign: 'center' },
  button: { backgroundColor: colors.primary, paddingHorizontal: spacing.lg, paddingVertical: spacing.sm + 4, borderRadius: radius.button },
  buttonText: { color: colors.onPrimary, fontSize: 15, fontWeight: '700' },
  close: { position: 'absolute', top: 56, right: spacing.md, paddingHorizontal: spacing.md, paddingVertical: spacing.sm, borderRadius: radius.pill, backgroundColor: colors.overlay },
  closeText: { color: colors.onPrimary, fontSize: 14, fontWeight: '600' },
});
