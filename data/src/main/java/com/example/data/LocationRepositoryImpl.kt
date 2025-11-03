package com.example.data

import android.content.Context
import com.example.domain.model.Location
import com.example.domain.model.LocationCategory
import com.example.domain.repository.LocationRepository
import dagger.hilt.android.qualifiers.ApplicationContext
import jakarta.inject.Inject
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withContext

class LocationRepositoryImpl @Inject constructor(
    @ApplicationContext private val res: Context
) : LocationRepository {

    override fun getLocationsAll(): Flow<List<Location>> {
        val sourceFlow = FakeApiService.allLocations

        return sourceFlow.map { dataEntries ->
            dataEntries.map { dataEntry ->
                mapLocationToDomainModel(dataEntry)
            }
        }
    }

    // assuming that we can always fetch a list of items by locationCategory as lC is exhaustive and lists are hard-coded..
    override fun getLocationsByCategory(category: LocationCategory): Flow<List<Location>> {
        val sourceFlow = FakeApiService.getLocationsByCategory(category)

        return sourceFlow.map { dataEntries ->
            dataEntries.map { dataEntry ->
                mapLocationToDomainModel(dataEntry)
            }
        }
    }

    override fun getFavourites(): Flow<List<Location>> {
        val sourceFlow = FakeApiService.getFavourites() // flow from the database

        return sourceFlow.map { dataEntries -> // map this flow to filter into domain flow and pass up
            dataEntries.map { dataEntry -> mapLocationToDomainModel(dataEntry) }
        }
    }

    override fun getLocationById(id: Long): Flow<Location?> {
        return FakeApiService.getLocationStreamById(id) // taking a flow data entry
            .map { dataEntry -> // mapping it to its value to manipulate that in a context where we still return manipulated value as a flow
                dataEntry?.let { mapLocationToDomainModel(it) } // map it to a domain model to pass up
            }
    }

    override suspend fun getRandomId(): Long {
//        return FakeApiService.getRandomId() in this case, suspend is architecturally incorrect
        // the calculation is super fast so its okay but at no point do we leave Dispatchers.Main which
        // would be a problem if this was a complex calculation.
        // with Thread.sleep simulating network call UI freezes here.

        return withContext(Dispatchers.IO) { // frees up Dispatchers.Main
            FakeApiService.getRandomId()
        // delay on button click but can still interact with the app (if returns but have navigated away it does not take me back...
        // I think this is because of viewModel lifecycle and that the return is emitted -
        // launchedEffect has been destroyed even though viewModel remains it was the launched effect that observed the emission?)
        }
    }

    override suspend fun getCategories(): List<LocationCategory> {
        return LocationCategory.entries
    }

    override fun toggleFavourite(locationId: Long) {
        FakeApiService.toggleFavourite(locationId)
    }


    private fun mapLocationToDomainModel(
        locationDataEntry: FakeApiService.LocationDataEntry
    ) : Location {
        return Location(
            id = locationDataEntry.id,
            name = res.getString(locationDataEntry.nameRes),
            address = res.getString(locationDataEntry.addressRes),
            description = res.getString(locationDataEntry.descriptionRes),
            imageIdentifier = locationDataEntry.imageIdentifier,
            rating = locationDataEntry.rating,
            isCarbonCapturing = locationDataEntry.isCarbonCapturing,
            category = locationDataEntry.category,
            isFavourite = locationDataEntry.isFavourite
        )
    }

}
