import {Pipe, PipeTransform} from '@angular/core';

@Pipe({
  name: 'matIconFontSet',
  standalone: true
})
export class MatIconFontSetPipe implements PipeTransform {

  transform(value: string): string {
    if (value === "play_arrow") {
      return "material-icons";
    }

    return "material-symbols-outlined";
  }

}
