import {Injectable} from '@angular/core';
import {DeviceType} from './device-type.enum';

@Injectable({
  providedIn: 'root'
})
export class DeviceService {

  getDeviceType(): DeviceType {
    const width = window.innerWidth;
    const height = window.innerHeight;

    const min = Math.min(width, height);
    const max = Math.max(width, height);

    // Mobile
    if (min < 600) {
      return DeviceType.MOBILE;
    }

    const isTouch =
      'ontouchstart' in window ||
      navigator.maxTouchPoints > 0;

    // Totem: portrait orientation with wide screen (1080x1920)
    // height > width rules out landscape desktops; min >= 1000 rules out phones/tablets
    if (height > width && min >= 1000) {
      return DeviceType.TOTEM;
    }

    // Tablet (800x1280, 1280x800, etc.)
    if (
      isTouch &&
      min >= 600 &&
      max <= 1366
    ) {
      return DeviceType.TABLET;
    }

    return DeviceType.DESKTOP;
  }

  isTablet(): boolean {
    return this.getDeviceType() === DeviceType.TABLET;
  }

  isDesktop(): boolean {
    return this.getDeviceType() === DeviceType.DESKTOP;
  }

  isTotem(): boolean {
    return this.getDeviceType() === DeviceType.TOTEM;
  }

  isPortrait(): boolean {
    return window.innerHeight > window.innerWidth;
  }

  isLandscape(): boolean {
    return window.innerWidth > window.innerHeight;
  }
}
