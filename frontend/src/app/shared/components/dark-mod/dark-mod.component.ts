import { Component, OnInit, signal } from '@angular/core';

@Component({
  imports: [],
  selector: 'app-dark-mod',
  styleUrl: './dark-mod.component.css',
  templateUrl: './dark-mod.component.html',
})
export class DarkModComponent implements OnInit {
  isDarkMode = signal<boolean>(false);

  ngOnInit(): void {
    let mode = localStorage.getItem('mode');
    if (mode && mode === 'dark') {
      this.isDarkMode.set(true)
    }
  }

  toggleTheme() {
    this.isDarkMode.update(mode => !mode);

    if (this.isDarkMode()) {
      document.body.classList.add('dark');
      localStorage.setItem('mode', 'dark');
    } else {
      document.body.classList.remove('dark');
      localStorage.setItem('mode', 'light');
    }
  }
}
