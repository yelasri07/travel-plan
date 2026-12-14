import { Pipe, PipeTransform } from '@angular/core';

@Pipe({
    name: 'roleColor',
    standalone: true,
})
export class RoleColorPipe implements PipeTransform {
    private readonly roleStyles: Record<string, string> = {
        ADMIN: 'text-danger',
        TRAVEL_MANAGER: 'text-accent',
        TRAVELER: 'text-dim',
    };

    private readonly defaultStyle = 'bg-surface-high text-dim border-border';

    transform(role: string | null | undefined): string {
        if (!role) {
            return this.defaultStyle;
        }

        const normalizedRole = role.toUpperCase().replace(/^ROLE_/, '').trim();

        return this.roleStyles[normalizedRole] ?? this.defaultStyle;
    }
}