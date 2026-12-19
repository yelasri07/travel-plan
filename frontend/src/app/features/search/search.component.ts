import { Component, DestroyRef, inject, OnInit, signal } from '@angular/core';
import { takeUntilDestroyed } from '@angular/core/rxjs-interop';
import { Subject, catchError, debounceTime, finalize, of, switchMap } from 'rxjs';
import { COUNTRIES } from '../../core/constants/countries';
import { SearchFilters } from '../../core/interfaces/search.interface';
import { Travel } from '../../core/interfaces/travel.interface';
import { SearchService } from '../../core/services/search.service';
import { PaginationComponent } from '../../shared/components/pagination/pagination.component';
import { TravelCardComponent } from '../../shared/components/travel-card/travel-card.component';

@Component({
  imports: [TravelCardComponent, PaginationComponent],
  selector: 'app-search',
  styleUrl: './search.component.css',
  templateUrl: './search.component.html',
})
export class SearchComponent implements OnInit {
  private searchService = inject(SearchService);
  private destroyRef = inject(DestroyRef);

  readonly countries = COUNTRIES;
  readonly pageSize = 8;

  query = signal('');
  country = signal('');
  minPrice = signal<number | null>(null);
  maxPrice = signal<number | null>(null);
  startDate = signal('');
  endDate = signal('');

  results = signal<Travel[]>([]);
  loading = signal(true);
  failed = signal(false);

  page = signal(0);
  totalPages = signal(0);
  totalElements = signal(0);

  suggestions = signal<string[]>([]);
  suggestionsOpen = signal(false);
  activeSuggestion = signal(-1);

  private readonly suggestionTerms = new Subject<string>();
  private searchId = 0;

  constructor() {
    // wait 250ms after the last key, cancel the previous call if the user keeps typing
    this.suggestionTerms.pipe(
      debounceTime(250),
      switchMap(term => {
        const trimmed = term.trim();
        if (trimmed.length < 2) {
          return of([]);
        }
        // autocomplete problems must never show an error: just show no suggestions
        return this.searchService.autocomplete(trimmed).pipe(catchError(() => of([])));
      }),
      takeUntilDestroyed(),
    ).subscribe(suggestions => {
      this.suggestions.set(suggestions);
      this.activeSuggestion.set(-1);
      this.suggestionsOpen.set(suggestions.length > 0 && this.query().trim().length >= 2);
    });
  }

  ngOnInit(): void {
    this.runSearch();
  }

  onQueryInput(value: string) {
    this.query.set(value);
    this.suggestionsOpen.set(false);
    this.activeSuggestion.set(-1);

    if (value.trim().length < 2) {
      this.suggestions.set([]);
    }
    this.suggestionTerms.next(value);
  }

  onQueryKeydown(event: KeyboardEvent) {
    const suggestions = this.suggestions();

    if (event.key === 'ArrowDown' && suggestions.length > 0) {
      event.preventDefault();
      this.suggestionsOpen.set(true);
      this.activeSuggestion.update(index => (index + 1) % suggestions.length);
    } else if (event.key === 'ArrowUp' && suggestions.length > 0) {
      event.preventDefault();
      this.suggestionsOpen.set(true);
      this.activeSuggestion.update(index => (index - 1 + suggestions.length) % suggestions.length);
    } else if (event.key === 'Enter' && this.suggestionsOpen() && this.activeSuggestion() >= 0) {
      // pick the highlighted suggestion instead of submitting the form
      event.preventDefault();
      this.selectSuggestion(suggestions[this.activeSuggestion()]);
    } else if (event.key === 'Escape') {
      this.closeSuggestions();
    }
  }

  selectSuggestion(suggestion: string) {
    this.query.set(suggestion);
    this.closeSuggestions();
    this.suggestions.set([]);
    this.page.set(0);
    this.runSearch();
  }

  closeSuggestions() {
    this.suggestionsOpen.set(false);
    this.activeSuggestion.set(-1);
  }

  onSearchBoxFocusOut(event: FocusEvent) {
    const box = event.currentTarget as HTMLElement | null;
    const next = event.relatedTarget as Node | null;

    if (!box || !next || !box.contains(next)) {
      this.closeSuggestions();
    }
  }

  onSubmit(event: Event) {
    event.preventDefault();
    this.closeSuggestions();
    this.page.set(0);
    this.runSearch();
  }

  onCountryChange(value: string) {
    this.country.set(value);
  }

  onMinPriceInput(event: Event) {
    this.minPrice.set(this.readPrice(event));
  }

  onMaxPriceInput(event: Event) {
    this.maxPrice.set(this.readPrice(event));
  }

  onStartDateChange(event: Event) {
    this.startDate.set((event.target as HTMLInputElement).value);
  }

  onEndDateChange(event: Event) {
    this.endDate.set((event.target as HTMLInputElement).value);
  }

  clearSearch() {
    this.query.set('');
    this.country.set('');
    this.minPrice.set(null);
    this.maxPrice.set(null);
    this.startDate.set('');
    this.endDate.set('');
    this.suggestions.set([]);
    this.closeSuggestions();
    this.page.set(0);
    this.runSearch();
  }

  onPageChange(page: number) {
    if (page < 0 || page >= this.totalPages()) {
      return;
    }
    this.page.set(page);
    this.runSearch();
  }

  retry() {
    this.runSearch();
  }

  private runSearch() {
    const id = ++this.searchId;
    this.loading.set(true);
    this.failed.set(false);

    this.searchService.search(this.query(), this.currentFilters(), this.page(), this.pageSize)
      .pipe(
        takeUntilDestroyed(this.destroyRef),
        // a newer search replaced this one: do not touch the loading state
        finalize(() => {
          if (id === this.searchId) {
            this.loading.set(false);
          }
        }),
      )
      .subscribe({
        next: res => {
          if (id !== this.searchId) {
            return;
          }
          this.results.set(res.content);
          this.page.set(res.number);
          this.totalPages.set(res.totalPages);
          this.totalElements.set(res.totalElements);
        },
        // we do not throw the error (no red toast):
        // the page shows a message and the rest of the app still works
        error: () => {
          if (id !== this.searchId) {
            return;
          }
          this.results.set([]);
          this.totalPages.set(0);
          this.totalElements.set(0);
          this.failed.set(true);
        },
      });
  }

  private currentFilters(): SearchFilters {
    return {
      country: this.country(),
      minPrice: this.minPrice(),
      maxPrice: this.maxPrice(),
      startDate: this.startDate(),
      endDate: this.endDate(),
    };
  }

  private readPrice(event: Event): number | null {
    const value = (event.target as HTMLInputElement).value;
    if (value === '') {
      return null;
    }
    const parsed = Number(value);
    return Number.isNaN(parsed) ? null : parsed;
  }
}
