import {Component, inject, OnInit, signal, WritableSignal} from '@angular/core';
import {AppPanelTitle} from '../../../shared/components/app-panel-title/app-panel-title';
import {AbstractControl, FormBuilder, FormGroup, ReactiveFormsModule, Validators} from '@angular/forms';
import {NotificationService} from '../../../services/notification-service';
import {LineSmt, PartNumber} from '../../../services/checklist/checklist-service';
import {MatFormFieldModule} from '@angular/material/form-field';
import {MatInputModule} from '@angular/material/input';
import {MatSelectModule} from '@angular/material/select';
import {FaiDynamicSections} from '../fai-dynamic-sections/fai-dynamic-sections';
import {AuthService} from '../../../services/auth.service';
import {AppButtonComponent} from '../../../components/app-button/app-button.component';
import {IFaiSection} from '../../../models/fai';

@Component({
  selector: 'app-fai-form',
  imports: [
    AppPanelTitle,
    ReactiveFormsModule,
    MatFormFieldModule,
    MatInputModule,
    MatSelectModule,
    FaiDynamicSections,
    AppButtonComponent,
  ],
  templateUrl: './fai-form.html',
  styleUrl: './fai-form.scss',
})
export class FaiForm implements OnInit {
  private readonly _toast: NotificationService = inject(NotificationService);
  private readonly _authService: AuthService = inject(AuthService);
  private readonly _fb: FormBuilder = inject(FormBuilder);

  protected faiForm: WritableSignal<FormGroup>;
  // TODO: alter types when integrate with backend
  protected readonly lineSmtList: WritableSignal<LineSmt[]> = signal([]);
  protected readonly workShiftList: WritableSignal<LineSmt[]> = signal([]);
  protected readonly partNumberList: WritableSignal<PartNumber[]> = signal([]);
  protected readonly acceptFlux: WritableSignal<PartNumber[]> = signal([])

  protected readonly faiSections: WritableSignal<IFaiSection[]> = signal([]);

  constructor() {
    this.faiForm = signal(this._fb.group({
      lineSmt: ['', [Validators.required]],
      workShift: ['', [Validators.required]],
      productPN: ['', [Validators.required]],
      revPCB: ['', [Validators.required, Validators.minLength(1), Validators.maxLength(50)]],
      createdBy: ['', [Validators.required, Validators.minLength(1), Validators.maxLength(100)]],
      observations: ['', [Validators.maxLength(150)]]
    }));
  }

  public ngOnInit(): void {
    const control: AbstractControl<any, any, any> = this.faiForm().controls['createdBy'];
    control.setValue(this._authService.getUserName());
    control.disable();

    // only for demonstration
    const smt = [{name: "SMT1", id: 1}, {name: "SMT2", id: 2}, {name: "SMT3", id: 3}];
    const work = [{name: "1º Turno", id: 1}, {name: "2º Turno", id: 2}, {name: "3º Turno", id: 3}];
    const pn = [{partNumber: "PART-1852", id: 1}, {partNumber: "PART-5455", id: 2}, {partNumber: "PART-A002", id: 3}];
    const flux = [{partNumber: "Fluxo Padrão", id: 1}, {partNumber: "Fluxo 121", id: 2}, {partNumber: "Fluxo A52", id: 3}, {partNumber: "Fluxo 54", id: 4}];

    this.lineSmtList.set(smt as LineSmt[] );
    this.workShiftList.set(work as LineSmt[] );
    this.partNumberList.set(pn as PartNumber[] );
    this.acceptFlux.set(flux as PartNumber[] );
  }

  public onFormSubmit(event: Event): void {
    event.preventDefault();
    event.stopPropagation();
  }

  public onSubmit(): void {
  }
}
