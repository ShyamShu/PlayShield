
import { Component } from '@angular/core';
import { RouterLink } from '@angular/router';

@Component({
  selector: 'app-dashboard',
  standalone: true,
  templateUrl: './dashboard.html',
  styleUrl: './dashboard.css',
  imports: [RouterLink],
})
export class DashboardComponent {

  // Demo data for the PayShield AI portfolio simulation.
  readonly stats = [
    {
      title: 'Total Transactions',
      value: '24,580',
      change: '+12.8%',
      description: 'Compared to last month',
      icon: 'transactions',
    },
    {
      title: 'Approved Transactions',
      value: '22,940',
      change: '93.3%',
      description: 'Approval rate',
      icon: 'approved',
    },
    {
      title: 'Flagged Transactions',
      value: '1,240',
      change: '5.0%',
      description: 'Require risk review',
      icon: 'flagged',
    },
    {
      title: 'Blocked Transactions',
      value: '400',
      change: '1.6%',
      description: 'High-risk transactions',
      icon: 'blocked',
    },
  ];

  readonly recentTransactions = [
    {
      id: 'TXN-1001',
      customer: 'Customer A',
      amount: '₹45,000',
      status: 'Approved',
      risk: 'Low',
      time: '10:42 AM',
    },
    {
      id: 'TXN-1002',
      customer: 'Customer B',
      amount: '₹1,25,000',
      status: 'Flagged',
      risk: 'High',
      time: '10:38 AM',
    },
    {
      id: 'TXN-1003',
      customer: 'Customer C',
      amount: '₹8,500',
      status: 'Approved',
      risk: 'Low',
      time: '10:31 AM',
    },
    {
      id: 'TXN-1004',
      customer: 'Customer D',
      amount: '₹75,000',
      status: 'Blocked',
      risk: 'Critical',
      time: '10:25 AM',
    },
    {
      id: 'TXN-1005',
      customer: 'Customer E',
      amount: '₹32,000',
      status: 'Flagged',
      risk: 'Medium',
      time: '10:19 AM',
    },
  ];
}
