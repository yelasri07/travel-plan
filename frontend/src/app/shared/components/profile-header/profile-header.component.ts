import { Component, input } from '@angular/core';
import { User } from '../../../core/interfaces/user.interface';
import { RoleColorPipe } from '../../pipes/role-color.pipe';
import { DatePipe, TitleCasePipe } from '@angular/common';

@Component({
  imports: [TitleCasePipe, RoleColorPipe, DatePipe],
  selector: 'app-profile-header',
  styleUrl: './profile-header.component.css',
  templateUrl: './profile-header.component.html',
})
export class ProfileHeaderComponent {

  user = input.required<User>()

}
