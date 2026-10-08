import { Component } from '@angular/core';
import { RouterOutlet } from '@angular/router';
import { HeaderComponent } from "../../shared/components/header/header.component";

@Component({
  imports: [RouterOutlet, HeaderComponent],
  selector: 'app-main',
  styleUrl: './main.component.css',
  templateUrl: './main.component.html',
})
export class MainComponent {}
