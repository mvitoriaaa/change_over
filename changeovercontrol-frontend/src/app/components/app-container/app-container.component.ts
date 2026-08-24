import {Component, input} from '@angular/core';
import {MatCardModule} from '@angular/material/card';
import {CommonModule, NgOptimizedImage} from '@angular/common';

@Component({
  selector: 'app-container',
  standalone: true,
  imports: [MatCardModule, CommonModule, NgOptimizedImage],
  templateUrl: './app-container.component.html',
  styleUrls: ['./app-container.component.scss']
})
export class ContainerComponent {

  // Imagem
  imageSrc = input<string>('');
  imageAlt = input<string>('Imagem');
  imageWidth = input<string>('200px');
  imageHeight = input<string>('200px');

  // Estado do layout
  isMenuCollapsed = input<boolean>(false);

  // Mensagem personalizada para vazio
  showEmptyMessage = input<boolean>(false);
  emptyTitle = input<string>('Nenhum Usuário Registrado');
  emptySubtitle = input<string>('Clique em "Cadastrar Usuário" para começar a cadastrar.');
}
