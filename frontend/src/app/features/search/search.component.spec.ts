import { ComponentFixture, TestBed } from '@angular/core/testing';
import { provideRouter } from '@angular/router';
import { of, throwError } from 'rxjs';
import { vi } from 'vitest';
import { SearchComponent } from './search.component';
import { SearchService } from '../../core/services/search.service';
import { Pagination } from '../../core/interfaces/pagination.interface';
import { Travel } from '../../core/interfaces/travel.interface';

function travel(id: string): Travel {
  return {
    id: id, title: 'Trip ' + id, description: 'desc', start_date: new Date('2027-05-01'),
    end_date: new Date('2027-05-05'), price: '500', transportation_details: '',
    destinations: [], activities: [], user_id: 'manager-1', created_at: new Date(),
    updated_at: new Date(), media_url: [], status: 'UPCOMING'
  };
}

function page(content: Travel[], number = 0, totalPages = 1, totalElements = content.length): Pagination<Travel> {
  return {
    content: content, empty: content.length === 0, first: number === 0,
    last: number === totalPages - 1, number: number, numberOfElements: content.length,
    size: 8, totalElements: totalElements, totalPages: totalPages
  };
}

describe('SearchComponent', () => {
  let fixture: ComponentFixture<SearchComponent>;
  let component: SearchComponent;
  let searchService: any;

  // creates the component with fake answers from the search-service
  async function setup(searchAnswer: any, autocompleteAnswer: any = of([])) {
    searchService = {
      search: vi.fn(() => searchAnswer),
      autocomplete: vi.fn(() => autocompleteAnswer),
    };

    await TestBed.configureTestingModule({
      imports: [SearchComponent],
      providers: [
        provideRouter([]),
        { provide: SearchService, useValue: searchService },
      ],
    }).compileComponents();

    fixture = TestBed.createComponent(SearchComponent);
    component = fixture.componentInstance;
    fixture.detectChanges();
  }

  it('should load all travels on init', async () => {
    // Arrange + Act
    await setup(of(page([travel('1')])));

    // Assert
    expect(searchService.search).toHaveBeenCalledWith(
      '',
      { country: '', minPrice: null, maxPrice: null, startDate: '', endDate: '' },
      0,
      8
    );
  });

  it('should show one card per travel found', async () => {
    // Arrange + Act
    await setup(of(page([travel('1'), travel('2')])));

    // Assert
    const cards = fixture.nativeElement.querySelectorAll('article');
    expect(cards.length).toBe(2);
    expect(fixture.nativeElement.textContent).toContain('Trip 1');
    expect(fixture.nativeElement.textContent).toContain('2 travels found');
  });

  it('should show the empty message when nothing is found', async () => {
    // Arrange + Act
    await setup(of(page([])));

    // Assert
    expect(fixture.nativeElement.textContent).toContain('No travels found');
  });

  it('should show a message (not crash) when the service is down', async () => {
    // Arrange + Act
    await setup(throwError(() => ({ status: 503 })));

    // Assert
    expect(component.failed()).toBe(true);
    expect(fixture.nativeElement.textContent).toContain('Search is not available right now');
  });

  it('should load again when clicking "Try again"', async () => {
    // Arrange
    await setup(throwError(() => ({ status: 503 })));
    const button = Array.from(fixture.nativeElement.querySelectorAll('button'))
      .find((b: any) => b.textContent.includes('Try again')) as HTMLButtonElement;

    // Act
    button.click();

    // Assert
    expect(searchService.search).toHaveBeenCalledTimes(2);
  });

  it('should send the filters and go back to page 0 when submitting', async () => {
    // Arrange
    await setup(of(page([travel('1')], 0, 2, 10)));

    const countrySelect: HTMLSelectElement = fixture.nativeElement.querySelector('#search-country');
    countrySelect.value = 'Japan';
    countrySelect.dispatchEvent(new Event('change'));

    const minPriceInput: HTMLInputElement = fixture.nativeElement.querySelector('#search-min-price');
    minPriceInput.value = '100';
    minPriceInput.dispatchEvent(new Event('input'));

    const maxPriceInput: HTMLInputElement = fixture.nativeElement.querySelector('#search-max-price');
    maxPriceInput.value = '2000';
    maxPriceInput.dispatchEvent(new Event('input'));

    const startDateInput: HTMLInputElement = fixture.nativeElement.querySelector('#search-start-date');
    startDateInput.value = '2027-06-01';
    startDateInput.dispatchEvent(new Event('change'));

    const endDateInput: HTMLInputElement = fixture.nativeElement.querySelector('#search-end-date');
    endDateInput.value = '2027-06-30';
    endDateInput.dispatchEvent(new Event('change'));

    const queryInput: HTMLInputElement = fixture.nativeElement.querySelector('#search-input');
    queryInput.value = 'japan';
    queryInput.dispatchEvent(new Event('input'));

    // go to page 2 first (pagination shows buttons 1 and 2)
    const pageTwoButton = Array.from(fixture.nativeElement.querySelectorAll('app-pagination button'))
      .find((b: any) => b.textContent.trim() === '2') as HTMLButtonElement;
    pageTwoButton.click();
    expect(searchService.search).toHaveBeenLastCalledWith('japan', expect.anything(), 1, 8);

    // Act
    const form: HTMLFormElement = fixture.nativeElement.querySelector('form');
    form.dispatchEvent(new Event('submit'));

    // Assert
    expect(searchService.search).toHaveBeenLastCalledWith(
      'japan',
      { country: 'Japan', minPrice: 100, maxPrice: 2000, startDate: '2027-06-01', endDate: '2027-06-30' },
      0,
      8
    );
  });

  it('should clear the search and filters', async () => {
    // Arrange
    await setup(of(page([travel('1')])));
    component.query.set('japan');
    component.country.set('Japan');
    component.minPrice.set(100);
    component.startDate.set('2027-06-01');

    // Act
    const clearButton = Array.from(fixture.nativeElement.querySelectorAll('button'))
      .find((b: any) => b.textContent.includes('Clear search')) as HTMLButtonElement;
    clearButton.click();

    // Assert
    expect(component.query()).toBe('');
    expect(component.country()).toBe('');
    expect(component.minPrice()).toBeNull();
    expect(component.startDate()).toBe('');
    expect(searchService.search).toHaveBeenLastCalledWith(
      '',
      { country: '', minPrice: null, maxPrice: null, startDate: '', endDate: '' },
      0,
      8
    );
  });

  it('should fetch autocomplete suggestions after a debounce', async () => {
    // Arrange
    await setup(of(page([])), of(['Japan', 'Japan trip']));
    vi.useFakeTimers();

    try {
      const input: HTMLInputElement = fixture.nativeElement.querySelector('#search-input');

      // Act: type "jap"
      input.value = 'jap';
      input.dispatchEvent(new Event('input'));

      // nothing yet: we wait 250ms
      expect(searchService.autocomplete).not.toHaveBeenCalled();

      vi.advanceTimersByTime(250);
      fixture.detectChanges();

      // Assert
      expect(searchService.autocomplete).toHaveBeenCalledWith('jap');
      expect(component.suggestions()).toEqual(['Japan', 'Japan trip']);
      expect(component.suggestionsOpen()).toBe(true);
      expect(fixture.nativeElement.querySelectorAll('[role="option"]').length).toBe(2);
      expect(input.getAttribute('aria-expanded')).toBe('true');
    } finally {
      vi.useRealTimers();
    }
  });

  it('should not ask for suggestions for less than 2 characters', async () => {
    // Arrange
    await setup(of(page([])), of(['Japan']));
    vi.useFakeTimers();

    try {
      // Act
      component.onQueryInput('j');
      vi.advanceTimersByTime(300);
      fixture.detectChanges();

      // Assert
      expect(searchService.autocomplete).not.toHaveBeenCalled();
      expect(component.suggestions()).toEqual([]);
    } finally {
      vi.useRealTimers();
    }
  });

  it('should keep working when autocomplete fails', async () => {
    // Arrange
    await setup(of(page([travel('1')])), throwError(() => ({ status: 503 })));
    vi.useFakeTimers();

    try {
      // Act
      component.onQueryInput('jap');
      vi.advanceTimersByTime(250);
      fixture.detectChanges();

      // Assert
      expect(component.suggestions()).toEqual([]);
      expect(component.suggestionsOpen()).toBe(false);
      expect(component.failed()).toBe(false);
      expect(fixture.nativeElement.querySelectorAll('article').length).toBe(1);
    } finally {
      vi.useRealTimers();
    }
  });

  it('should select a suggestion with the keyboard', async () => {
    // Arrange
    await setup(of(page([travel('1')])), of(['Japan', 'Japan trip']));
    vi.useFakeTimers();

    try {
      const input: HTMLInputElement = fixture.nativeElement.querySelector('#search-input');
      input.value = 'jap';
      input.dispatchEvent(new Event('input'));
      vi.advanceTimersByTime(250);
      fixture.detectChanges();

      // Act: ArrowDown twice selects "Japan trip", Enter uses it
      input.dispatchEvent(new KeyboardEvent('keydown', { key: 'ArrowDown' }));
      fixture.detectChanges();
      expect(component.activeSuggestion()).toBe(0);
      expect(input.getAttribute('aria-activedescendant')).toBe('search-suggestion-0');

      input.dispatchEvent(new KeyboardEvent('keydown', { key: 'ArrowDown' }));
      fixture.detectChanges();
      expect(component.activeSuggestion()).toBe(1);

      input.dispatchEvent(new KeyboardEvent('keydown', { key: 'Enter' }));

      // Assert
      expect(component.query()).toBe('Japan trip');
      expect(component.suggestionsOpen()).toBe(false);
      expect(searchService.search).toHaveBeenLastCalledWith('Japan trip', expect.anything(), 0, 8);
    } finally {
      vi.useRealTimers();
    }
  });

  it('should close the suggestions on Escape', async () => {
    // Arrange
    await setup(of(page([])), of(['Japan']));
    vi.useFakeTimers();

    try {
      component.onQueryInput('jap');
      vi.advanceTimersByTime(250);
      fixture.detectChanges();
      expect(component.suggestionsOpen()).toBe(true);

      // Act
      component.onQueryKeydown(new KeyboardEvent('keydown', { key: 'Escape' }));

      // Assert
      expect(component.suggestionsOpen()).toBe(false);
      expect(component.activeSuggestion()).toBe(-1);
    } finally {
      vi.useRealTimers();
    }
  });
});
