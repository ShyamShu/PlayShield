
import { Component } from '@angular/core';
import { RouterOutlet } from '@angular/router';
import { AppHeader } from '../../shared/components/app-header/app-header';

@Component({
  selector: 'app-shell',
  standalone: true,
  imports: [RouterOutlet, AppHeader],
  templateUrl: './app-shell.html',
  styleUrl: './app-shell.css',
})
export class AppShellComponent {}
