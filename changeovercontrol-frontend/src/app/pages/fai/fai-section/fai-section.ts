import {
  ChangeDetectionStrategy,
  Component,
  input,
  InputSignal,
  model,
  ModelSignal,
  OnInit,
  output,
  OutputEmitterRef,
  signal,
  WritableSignal
} from '@angular/core';
import {IFaiSection, IFaiSectionGroup} from '../../../models/fai';
import {MatExpansionModule} from '@angular/material/expansion';
import {FormControl, ReactiveFormsModule, Validators} from '@angular/forms';
import {FaiGroup} from '../fai-group/fai-group';
import {AppButtonComponent} from '../../../components/app-button/app-button.component';
import {scrollToId} from '../../../shared/utils/html.utils';

@Component({
  selector: 'app-fai-section',
  imports: [
    MatExpansionModule,
    ReactiveFormsModule,
    FaiGroup,
    AppButtonComponent
  ],
  templateUrl: './fai-section.html',
  styleUrl: './fai-section.scss',
  changeDetection: ChangeDetectionStrategy.OnPush,
})
export class FaiSection implements OnInit {
  public readonly section: ModelSignal<IFaiSection> = model.required();
  public readonly index: InputSignal<number> = input.required();
  public readonly onDelete: OutputEmitterRef<void> = output();
  protected readonly panelOpenState: WritableSignal<boolean> = signal(false);
  protected readonly showInput: WritableSignal<boolean> = signal(false);
  protected readonly inputControl: FormControl<string | null> = new FormControl(
    "",
    [Validators.required, Validators.minLength(1), Validators.maxLength(50)]
  );

  private getEmptyGroup(position: number): Partial<IFaiSectionGroup> {
    return {
      name: `Grupo ${position + 1}`,
      items: [],
      saved: false
    }
  }

  public ngOnInit(): void {
    this.panelOpenState.set(!this.section().saved);
    this.inputControl.setValue(this.section().name);
  }

  public stopEvent(event: Event): void {
    event.stopPropagation();
    event.preventDefault();
  }

  public onPanelEvent(event: Event): void {
    if (this.showInput()) this.stopEvent(event);
  }

  public toggleInput(event?: Event): void {
    if (event) this.stopEvent(event);
    this.showInput.set(true);

    setTimeout(() => {
      const titleInput = document.getElementById(`inputTitle_${this.index()}`);
      titleInput?.focus();
    }, 100);

  }

  public onInputChange(): void {
    this.section().name = this.inputControl.value??`Seção ${this.index() + 1}`;
  }

  public onInputBlur(): void {
    this.section().name = this.section().name.trim();
    this.inputControl.setValue(this.section().name);

    setTimeout(() => {
      this.showInput.set(false);
    }, 100);
  }

  public addGroup(): void {
    this.section().groups.push(this.getEmptyGroup(this.section().groups.length) as IFaiSectionGroup);
    scrollToId(`section_${this.index()}_group_${this.section().groups.length}`, 'faiFormContainer');
  }

  public removeGroup(index: number): void {
    this.section().groups.splice(index, 1);
    scrollToId(`section_${this.index()}_group_${index}`, 'faiFormContainer');
  }
}
