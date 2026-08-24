import {
  AfterViewInit,
  Component,
  computed,
  ElementRef,
  inject,
  NgZone,
  OnDestroy,
  PLATFORM_ID,
  signal,
  ViewChild,
  ViewEncapsulation
} from '@angular/core';
import {isPlatformBrowser} from '@angular/common';
import Keyboard from 'simple-keyboard';
import {VirtualKeyboardService} from '../../../services/virtual-keyboard.service';

@Component({
  selector: 'app-virtual-keyboard',
  standalone: true,
  templateUrl: './app-virtual-keyboard.html',
  styleUrl: './app-virtual-keyboard.scss',
  encapsulation: ViewEncapsulation.None,
})
export class AppVirtualKeyboardComponent implements AfterViewInit, OnDestroy {
  @ViewChild('keyboardContainer') keyboardContainer!: ElementRef<HTMLDivElement>;

  private readonly keyboardService = inject(VirtualKeyboardService);
  private readonly platformId = inject(PLATFORM_ID);
  private readonly ngZone = inject(NgZone);

  private keyboard: any;
  private orientationQuery!: MediaQueryList;
  private readonly _isPortrait = signal(true);

  readonly isVisible = computed(() => this.keyboardService.isVisible() && this._isPortrait());

  private readonly focusInHandler = (e: FocusEvent) => this.onGlobalFocusIn(e);
  private readonly focusOutHandler = () => this.onGlobalFocusOut();
  private readonly orientationHandler = () => {
    this.ngZone.run(() => {
      this._isPortrait.set(this.orientationQuery.matches);
      if (!this.orientationQuery.matches) {
        this.keyboardService.forceHide();
      }
    });
  };

  ngAfterViewInit(): void {
    if (!isPlatformBrowser(this.platformId)) return;

    this.orientationQuery = window.matchMedia('(orientation: portrait)');
    this._isPortrait.set(this.orientationQuery.matches);
    this.orientationQuery.addEventListener('change', this.orientationHandler);

    this.ngZone.runOutsideAngular(() => {
      document.addEventListener('focusin', this.focusInHandler);
      document.addEventListener('focusout', this.focusOutHandler);
    });

    this.initKeyboard();
  }

  private initKeyboard(): void {
    this.keyboard = new Keyboard('.totem-vkb', {
      onKeyPress: (key: string) => this.onKeyPress(key),
      layout: {
        default: [
          '1 2 3 4 5 6 7 8 9 0 {bksp}',
          'q w e r t y u i o p',
          'a s d f g h j k l ç',
          '{shift} z x c v b n m . , {shift}',
          '{pt} {space} {enter}'
        ],
        shift: [
          '! @ # $ % & * ( ) - {bksp}',
          'Q W E R T Y U I O P',
          'A S D F G H J K L Ç',
          '{shift} Z X C V B N M : ; {shift}',
          '{pt} {space} {enter}'
        ],
        pt: [
          'á é í ó ú â ê ô à {bksp}',
          'ã õ ü ë ï ö . , -',
          'Á É Í Ó Ú Â Ê Ô À',
          'Ã Õ _ ! ? + = / \\',
          '{default} {space}'
        ]
      },
      display: {
        '{bksp}': '⌫',
        '{shift}': '⇧',
        '{space}': 'Espaço',
        '{enter}': '↵',
        '{pt}': 'PT',
        '{default}': 'ABC'
      },
      theme: 'hg-theme-default'
    });
  }

  private onKeyPress(key: string): void {
    if (key === '{shift}') {
      const current = this.keyboard?.options?.layoutName ?? 'default';
      this.keyboard?.setOptions({ layoutName: current === 'shift' ? 'default' : 'shift' });
      return;
    }
    if (key === '{pt}') {
      this.keyboard?.setOptions({ layoutName: 'pt' });
      return;
    }
    if (key === '{default}') {
      this.keyboard?.setOptions({ layoutName: 'default' });
      return;
    }

    this.keyboardService.typeKey(key);

    const el = this.keyboardService.activeElement();
    if (el) {
      this.keyboard?.setInput(el.value);
    }

    if (this.keyboard?.options?.layoutName === 'shift') {
      this.keyboard?.setOptions({ layoutName: 'default' });
    }
  }

  private onGlobalFocusIn(event: FocusEvent): void {
    if (!this.keyboardService.isOnTotemRoute) return;
    if (!this._isPortrait()) return;

    const target = event.target as HTMLElement;
    if (target.tagName === 'INPUT' || target.tagName === 'TEXTAREA') {
      const el = target as HTMLInputElement | HTMLTextAreaElement;
      if (!el.readOnly && !(el as HTMLInputElement).disabled) {
        this.keyboardService.show(el);
        if (this.keyboard) {
          this.keyboard.setInput(el.value ?? '');
        }
        setTimeout(() => this.scrollIntoView(el), 300);
      }
    }
  }

  private onGlobalFocusOut(): void {
    this.keyboardService.hide();
    this.clearScroll();
  }

  private scrollIntoView(el: HTMLElement): void {
    const keyboardHeight = this.keyboardContainer.nativeElement?.parentElement?.offsetHeight ?? 380;
    document.body.style.paddingBottom = keyboardHeight + 'px';
    const rect = el.getBoundingClientRect();
    const availableHeight = window.innerHeight - keyboardHeight - 16;
    if (rect.bottom > availableHeight) {
      el.scrollIntoView({ behavior: 'smooth', block: 'center' });
    }
  }

  private clearScroll(): void {
    document.body.style.paddingBottom = '';
  }

  onMouseDown(event: MouseEvent): void {
    event.preventDefault();
    this.keyboardService.cancelHide();
  }

  ngOnDestroy(): void {
    this.orientationQuery?.removeEventListener('change', this.orientationHandler);
    document.removeEventListener('focusin', this.focusInHandler);
    document.removeEventListener('focusout', this.focusOutHandler);
    this.keyboard?.destroy();
  }
}
