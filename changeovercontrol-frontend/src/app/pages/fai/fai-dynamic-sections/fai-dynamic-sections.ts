import {Component, input, InputSignal, model, ModelSignal, OnInit} from '@angular/core';
import {IFaiSection} from '../../../models/fai';
import {AppButtonComponent} from '../../../components/app-button/app-button.component';
import {FaiSection} from '../fai-section/fai-section';
import {scrollToId} from '../../../shared/utils/html.utils';

@Component({
  selector: 'app-fai-dynamic-sections',
  imports: [
    AppButtonComponent,
    FaiSection
  ],
  templateUrl: './fai-dynamic-sections.html',
  styleUrl: './fai-dynamic-sections.scss',
})
export class FaiDynamicSections implements  OnInit {
  public readonly disabled:InputSignal<boolean> = input(false);
  public readonly sections: ModelSignal<IFaiSection[]> = model.required();

  private getEmptySection(position: number): Partial<IFaiSection> {
    return {
      name: `Seção ${position + 1}`,
      groups: [],
      saved: false
    }
  }

  public ngOnInit(): void {

  }

  public addSection() {
    this.sections.update(sections => [...sections, this.getEmptySection(sections.length) as IFaiSection]);
    scrollToId(`section_${this.sections().length}`, 'faiFormContainer');
  }

  public removeSection(index: number): void {
    this.sections().splice(index, 1);
    scrollToId(`section_${index}`, 'faiFormContainer');
  }
}
