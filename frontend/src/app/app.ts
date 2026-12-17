import {Router, RouterOutlet} from '@angular/router';
import {Navbar} from './components/navbar/navbar';
import {Footer} from './components/footer/footer';
import {Assistant} from './components/assistant/assistant';
import { Component, inject, signal } from '@angular/core';




@Component({
  selector: 'app-root',
  imports: [RouterOutlet, Navbar, Footer, Assistant],
  templateUrl: './app.html',
  styleUrl: './app.css'
})
export class App {
  protected readonly router = inject(Router);
  protected readonly title = signal('frontend');
}
