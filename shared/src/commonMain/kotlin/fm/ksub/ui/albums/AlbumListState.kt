package fm.ksub.ui.albums

import fm.ksub.domain.usecases.EntityListState
import fm.ksub.domain.models.Album
import fm.ksub.domain.models.AlbumSortType

typealias AlbumListState = EntityListState<Album, AlbumSortType>
