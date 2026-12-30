
import { Component, input, computed } from '@angular/core';
import { NgClass } from '@angular/common';

export type CaseStatus =
  | 'OPEN'
  | 'IN_REVIEW'
  | 'ESCALATED'
  | 'RESOLVED'
  | 'CLOSED';

@Component({
  selector: 'app-status-badge',
  standalone: true,
  templateUrl: './status-badge.html',
  styleUrl: './status-badge.css',
  imports: [NgClass],
})
export class StatusBadge {

  readonly status = input.required<CaseStatus>();

  readonly label = computed(() =>
    this.status().replace('_', ' ')
  );

  readonly badgeClass = computed(() => {

    const classes: Record<CaseStatus, string> = {
      OPEN: 'status-open',
      IN_REVIEW: 'status-review',
      ESCALATED: 'status-escalated',
      RESOLVED: 'status-resolved',
      CLOSED: 'status-closed'
    };

    return classes[this.status()];
  });
}
