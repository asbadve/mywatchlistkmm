// maestro/07-signed-in-favorites-watchlist.yaml - "Inception" must be in neither list beforehand.
import { favoriteWatchlistRoundTripTest } from './favorite-watchlist';

favoriteWatchlistRoundTripTest('favorite + watchlist a movie, see it in My Fav, undo @signed-in', 'Inception', 'Movie');
