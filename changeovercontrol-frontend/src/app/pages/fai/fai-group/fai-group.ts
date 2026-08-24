import {
  ChangeDetectionStrategy,
  Component,
  inject,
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
import {IFaiGroupItem, IFaiItemAnswer, IFaiSectionGroup} from '../../../models/fai';
import {
  MatAccordion,
  MatExpansionPanel,
  MatExpansionPanelHeader,
  MatExpansionPanelTitle
} from '@angular/material/expansion';
import {FormBuilder, FormControl, FormGroup, ReactiveFormsModule, Validators} from '@angular/forms';
import {FaiItem} from '../fai-item/fai-item';
import {NotificationService} from '../../../services/notification-service';
import {MatInputModule} from '@angular/material/input';
import {MatFormFieldModule} from '@angular/material/form-field';
import {MatSelectModule} from '@angular/material/select';
import {FaiItemEnum} from '../../../shared/enums/FaiItemEnum';
import {AppButtonComponent} from '../../../components/app-button/app-button.component';
import {scrollToId} from '../../../shared/utils/html.utils';

@Component({
  selector: 'app-fai-group',
  imports: [
    MatAccordion,
    MatExpansionPanel,
    MatExpansionPanelHeader,
    MatExpansionPanelTitle,
    ReactiveFormsModule,
    FaiItem,
    MatFormFieldModule,
    MatInputModule,
    MatSelectModule,
    AppButtonComponent,
  ],
  templateUrl: './fai-group.html',
  styleUrl: './fai-group.scss',
  changeDetection: ChangeDetectionStrategy.OnPush,
})
export class FaiGroup implements OnInit {
  private readonly _fb: FormBuilder = inject(FormBuilder);
  private readonly _toast: NotificationService = inject(NotificationService);
  public readonly group: ModelSignal<IFaiSectionGroup> = model.required();
  public readonly index: InputSignal<number> = input.required();
  public readonly sectionIndex: InputSignal<number> = input.required();
  public readonly onDelete: OutputEmitterRef<void> = output();
  protected readonly panelOpenState: WritableSignal<boolean> = signal(false);
  protected readonly showInput: WritableSignal<boolean> = signal(false);
  protected readonly inputControl: FormControl<string | null> = new FormControl(
    "",
    [Validators.required, Validators.minLength(1), Validators.maxLength(50)]
  );
  protected readonly itemForm: WritableSignal<FormGroup>;
  protected readonly editIndex: WritableSignal<number> = signal(-1);
  protected readonly itemTypeOptions: string[] = [FaiItemEnum.TEXT, FaiItemEnum.OK, FaiItemEnum.NOK, FaiItemEnum.NA];

  constructor() {
    this.itemForm = signal(this._fb.group({
      description: ['', [Validators.required, Validators.minLength(1), Validators.maxLength(150)]],
      answer1: ['', [Validators.required]],
      answer2: [''],
      answer3: [''],
      answer4: [''],
    }));
  }

  private getEmptyItem(position: number): Partial<IFaiGroupItem> {
    const answerList: Partial<IFaiItemAnswer>[] = [];

    for (let i of [1,2,3,4]) {
      const newAnswer = this.itemForm().controls[`answer${i}`]?.value;
      if (newAnswer) {
        answerList.push({
          type: newAnswer
        });
      }
    }

    return {
      description: this.itemForm().controls['description'].value??`Item ${position + 1}`,
      answers: answerList as IFaiItemAnswer[],
      saved: false
    }
  }

  private updateItem(index: number): void {
    const auxUpdateItem: Partial<IFaiGroupItem> = {description: this.itemForm().controls['description'].value};

    const answerList: Partial<IFaiItemAnswer>[] = [];

    for (let i of [1,2,3,4]) {
      const newAnswer = this.itemForm().controls[`answer${i}`]?.value;
      if (newAnswer) {
        answerList.push({
          type: newAnswer
        });
      }
    }

    auxUpdateItem.answers = answerList as IFaiItemAnswer[];

    // only update item in current position in array
    // this.group().items[index] = auxUpdateItem as IFaiGroupItem;

    // update item in array and move it to the start of the array
    this.group().items.splice(index, 1);
    this.group().items = [auxUpdateItem as IFaiGroupItem, ...this.group().items];

    this.editIndex.set(-1);
    this.itemForm().reset();
  }

  public ngOnInit(): void {
    this.panelOpenState.set(!this.group().saved);
    this.inputControl.setValue(this.group().name);
  }

  public addItem(): void {
    if (this.itemForm().invalid) {
      this._toast.showWarning("Preencha os campos obrigatórios.");
      return;
    }

    if (this.editIndex() > -1) {
      this.updateItem(this.editIndex());
      return;
    }

    this.group().items = [
      this.getEmptyItem(this.group().items.length) as IFaiGroupItem,
      ...this.group().items
    ];
    this.itemForm().reset();
  }

  public removeItem(index: number): void {
    this.group().items.splice(index, 1);
  }

  public onEdit(index: number): void {
    this.editIndex.set(index);
    const auxItem: IFaiGroupItem = this.group().items[index];
    this.itemForm().controls['description'].setValue(auxItem.description);
    this.itemForm().controls[`answer1`].setValue(auxItem.answers[0].type);

    for (let i of [2,3,4]) {
      this.itemForm().controls[`answer${i}`].setValue(auxItem.answers[i-1]?.type??'');
    }

    scrollToId(`section_${this.sectionIndex()}_group_${this.index()}_form`);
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
      const titleInput = document.getElementById(`inputItemTitle_${this.index()}`);
      titleInput?.focus();
    }, 100);
  }

  public onInputChange(): void {
    this.group().name = this.inputControl.value??`Item ${this.index() + 1}`;
  }

  public onInputBlur(): void {
    this.group().name = this.group().name.trim();
    this.inputControl.setValue(this.group().name);

    setTimeout(() => {
      this.showInput.set(false);
    }, 100);
  }
}
