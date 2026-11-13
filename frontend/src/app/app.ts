import { Component, OnInit, signal } from '@angular/core';
import { RouterOutlet } from '@angular/router';
import { ToastContainerComponent } from "./shared/components/toast-container/toast-container.component";
import { PaypalCheckoutComponent } from "./shared/components/paypal-checkout/paypal-checkout.component";

@Component({
  selector: 'app-root',
  imports: [RouterOutlet, ToastContainerComponent, PaypalCheckoutComponent],
  templateUrl: './app.html',
  styleUrl: './app.css'
})
export class App implements OnInit {
  
  ngOnInit(): void {
    let mode = localStorage.getItem('mode');
    if (mode && mode === 'dark') {
      document.body.classList.add('dark')
    }
  }

}
