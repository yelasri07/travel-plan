import { Component, HostListener, inject, signal } from '@angular/core';
import { Router, RouterLink, RouterLinkActive } from '@angular/router';
import { AuthService } from '../../../core/services/auth.service';
import { User } from '../../../core/interfaces/user.interface';
import { DarkModComponent } from "../dark-mod/dark-mod.component";

@Component({
  imports: [RouterLink, RouterLinkActive, DarkModComponent],
  selector: 'app-header',
  styleUrl: './header.component.css',
  templateUrl: './header.component.html',
})
export class HeaderComponent {
  private authService = inject(AuthService)
  private router = inject(Router)

  currentUser = signal<User | null>(this.authService.currentUser())

  isVisibleDropDown = signal(false)
  isMobileMenuOpen = signal<boolean>(false);

  showDropDown(event: Event) {
    event.stopPropagation()
    this.isVisibleDropDown.update(p => !p)
  }

  toggleMobileMenu() {
    this.isMobileMenuOpen.update(state => !state);
  }

  @HostListener('document:click')
  hideDropDown() {
    this.isVisibleDropDown.set(false)
  }

  handleOnLogout() {
    this.authService.clearToken();
    this.authService.setCurrentUser(null)
    this.router.navigateByUrl('/auth/sign-in')
  }

}
