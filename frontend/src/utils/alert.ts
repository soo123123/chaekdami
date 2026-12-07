import { Alert, Platform } from 'react-native';

/** 웹에서는 Alert.alert가 동작하지 않아 window.alert를 쓴다. */
export function notify(title: string, message: string) {
  if (Platform.OS === 'web' && typeof window !== 'undefined') {
    window.alert(message ? `${title}\n${message}` : title);
    return;
  }

  Alert.alert(title, message);
}
