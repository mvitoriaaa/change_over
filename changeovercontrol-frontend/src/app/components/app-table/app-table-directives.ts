import {Directive, inject, input, InputSignal, TemplateRef} from '@angular/core';

@Directive({
  selector: '[actionButtons]',
  standalone: true,
})
export class ActionButtons{
  template = inject(TemplateRef);
  columnKey: InputSignal<string> = input.required();
}

@Directive({
  selector: '[customCell]',
  standalone: true,
})
export class CustomCell {
  template = inject(TemplateRef);
  columnKey: InputSignal<string> = input.required();
}
