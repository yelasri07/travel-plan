import { ComponentFixture, TestBed } from '@angular/core/testing';
import { provideRouter, RouterLink, RouterOutlet, RouterLinkActive } from '@angular/router';
import { By } from '@angular/platform-browser';
import { DashboardComponent } from './dashboard.component';
import { dashboardRoutes } from './dashboard.routes';

describe('DashboardComponent', () => {
  let fixture: ComponentFixture<DashboardComponent>;
  let component: DashboardComponent;

  beforeEach(async () => {
    await TestBed.configureTestingModule({
      imports: [DashboardComponent],
      providers: [provideRouter([])],
    }).compileComponents();

    fixture = TestBed.createComponent(DashboardComponent);
    component = fixture.componentInstance;
    fixture.detectChanges();
  });

  it('should create the dashboard component', () => {
    // Arrange
    const testComponent = component;

    // Act
    const isTruthy = Boolean(testComponent);

    // Assert
    expect(isTruthy).toBe(true);
    expect(testComponent).toBeInstanceOf(DashboardComponent);
  });

  it('should render the dashboard section and navigation bar', () => {
    // Arrange
    const compiled = fixture.nativeElement as HTMLElement;

    // Act
    const dashboardSection = compiled.querySelector('section.dashboard');
    const navElement = compiled.querySelector('nav');

    // Assert
    expect(dashboardSection).not.toBeNull();
    expect(dashboardSection?.classList.contains('px-10')).toBe(true);
    expect(dashboardSection?.classList.contains('py-5')).toBe(true);
    expect(navElement).not.toBeNull();
  });

  it('should render exactly seven navigation links with correct labels', () => {
    // Arrange
    const compiled = fixture.nativeElement as HTMLElement;

    // Act
    const navLinks = compiled.querySelectorAll('nav a');
    const linkTexts = Array.from(navLinks).map((link) => link.textContent?.trim());

    // Assert
    expect(navLinks.length).toBe(7);
    expect(linkTexts).toEqual(['Overview', 'Users', 'Travels', 'Payments', 'Managers', 'Feedback', 'Reports']);
  });

  it('should bind correct routerLink paths to navigation items', () => {
    // Arrange
    const debugElements = fixture.debugElement.queryAll(By.directive(RouterLink));

    // Act
    const linkPaths = debugElements.map(
      (de) => de.attributes['routerLink'] || de.nativeElement.getAttribute('routerLink')
    );

    // Assert
    expect(debugElements.length).toBe(7);
    expect(linkPaths).toEqual([
      '/dashboard/overview',
      '/dashboard/users',
      '/dashboard/travels',
      '/dashboard/payments',
      '/dashboard/managers',
      '/dashboard/feedback',
      '/dashboard/reports',
    ]);
  });

  it('should attach routerLinkActive directive to all navigation links', () => {
    // Arrange
    const routerLinkActiveElements = fixture.debugElement.queryAll(
      By.directive(RouterLinkActive)
    );

    // Act
    const activeDirectivesCount = routerLinkActiveElements.length;

    // Assert
    expect(activeDirectivesCount).toBe(7);
  });

  it('should render router-outlet inside the main container', () => {
    // Arrange
    const compiled = fixture.nativeElement as HTMLElement;
    const routerOutletDebug = fixture.debugElement.query(By.directive(RouterOutlet));

    // Act
    const mainContainer = compiled.querySelector('main');
    const routerOutletElement = compiled.querySelector('router-outlet');

    // Assert
    expect(mainContainer).not.toBeNull();
    expect(mainContainer?.classList.contains('max-w-[1400px]')).toBe(true);
    expect(routerOutletDebug).not.toBeNull();
    expect(routerOutletElement).not.toBeNull();
  });
});

describe('dashboardRoutes', () => {
  it('should have a default route that redirects to overview', () => {
    // Arrange
    const routes = dashboardRoutes;

    // Act
    const defaultRoute = routes.find((route) => route.path === '');

    // Assert
    expect(defaultRoute).toBeDefined();
    expect(defaultRoute?.redirectTo).toBe('overview');
    expect(defaultRoute?.pathMatch).toBe('full');
  });

  it('should define a lazy-loaded route for users', () => {
    // Arrange
    const routes = dashboardRoutes;

    // Act
    const usersRoute = routes.find((route) => route.path === 'users');

    // Assert
    expect(usersRoute).toBeDefined();
    expect(typeof usersRoute?.loadComponent).toBe('function');
  });

  it('should define a lazy-loaded route for travels', () => {
    // Arrange
    const routes = dashboardRoutes;

    // Act
    const travelsRoute = routes.find((route) => route.path === 'travels');

    // Assert
    expect(travelsRoute).toBeDefined();
    expect(typeof travelsRoute?.loadComponent).toBe('function');
  });

  it('should define a lazy-loaded route for payments', () => {
    // Arrange
    const routes = dashboardRoutes;

    // Act
    const paymentsRoute = routes.find((route) => route.path === 'payments');

    // Assert
    expect(paymentsRoute).toBeDefined();
    expect(typeof paymentsRoute?.loadComponent).toBe('function');
  });
});
