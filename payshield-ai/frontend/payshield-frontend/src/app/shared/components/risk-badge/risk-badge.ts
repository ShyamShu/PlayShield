import { Component, computed, input } from '@angular/core';
import { NgClass } from '@angular/common';

export type RiskLevel = 'LOW' | 'MEDIUM' | 'HIGH';

@Component({
  selector: 'app-risk-badge',
  standalone: true,
  imports: [NgClass],
  templateUrl: './risk-badge.html',
  styleUrl: './risk-badge.css'
})
export class RiskBadge {
  readonly risk = input.required<RiskLevel>();

  readonly label = computed(() => this.risk());

  readonly badgeClass = computed(() => {
    const classes: Record<RiskLevel, string> = {
      LOW: 'risk-low',
      MEDIUM: 'risk-medium',
      HIGH: 'risk-high'
    };

    return classes[this.risk()];
  });
}