// maestro/08-signed-in-tv-favorites-watchlist.yaml - "Breaking Bad" must be in neither list beforehand.
import { favoriteWatchlistRoundTripTest } from './favorite-watchlist';

favoriteWatchlistRoundTripTest('favorite + watchlist a TV show, see it in My Fav, undo @signed-in', 'Breaking Bad', 'TV');
