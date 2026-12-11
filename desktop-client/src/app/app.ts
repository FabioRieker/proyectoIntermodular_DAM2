import { Component, inject } from '@angular/core';
import { RouterLink, RouterLinkActive } from '@angular/router';
import {
  IonApp, IonSplitPane, IonMenu, IonHeader, IonToolbar, IonTitle, IonContent,
  IonList, IonItem, IonIcon, IonLabel, IonMenuToggle, IonRouterOutlet, IonNote
} from '@ionic/angular/standalone';
import { addIcons } from 'ionicons';
import { bugOutline, serverOutline, businessOutline, searchOutline, logOutOutline, statsChartOutline, cloudOfflineOutline } from 'ionicons/icons';
import { AuthService } from './core/auth.service';
import { NetworkService } from './core/network.service';

@Component({
  selector: 'app-root',
  templateUrl: './app.html',
  imports: [
    RouterLink, RouterLinkActive, IonApp, IonSplitPane, IonMenu, IonHeader, IonToolbar, IonTitle,
    IonContent, IonList, IonItem, IonIcon, IonLabel, IonMenuToggle, IonRouterOutlet, IonNote
  ]
})
export class App {
  auth = inject(AuthService);
  network = inject(NetworkService);

  // Opciones del menú lateral
  pages = [
    { title: 'Dashboard', url: '/dashboard', icon: 'stats-chart-outline' },
    { title: 'Vulnerabilities', url: '/vulnerabilities', icon: 'bug-outline' },
    { title: 'Assets', url: '/assets', icon: 'server-outline' },
    { title: 'ICT providers', url: '/providers', icon: 'business-outline' },
    { title: 'Audit', url: '/audit', icon: 'search-outline' }
  ];

  constructor() {
    addIcons({ bugOutline, serverOutline, businessOutline, searchOutline, logOutOutline, statsChartOutline, cloudOfflineOutline });
  }
}
