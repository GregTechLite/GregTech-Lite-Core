@file:JvmName("MoreCollectionsKt")
@file:Suppress("unused", "UnusedReceiverParameter")
package gregtechlite.gtlitecore.api.collection

import com.google.common.collect.HashBasedTable
import com.google.common.collect.HashBiMap
import com.google.common.collect.ImmutableMap
import com.google.common.collect.ImmutableSet
import it.unimi.dsi.fastutil.chars.Char2ObjectMap
import it.unimi.dsi.fastutil.chars.Char2ObjectOpenHashMap
import it.unimi.dsi.fastutil.ints.Int2ByteMap
import it.unimi.dsi.fastutil.ints.Int2ByteOpenHashMap
import it.unimi.dsi.fastutil.ints.Int2ObjectMap
import it.unimi.dsi.fastutil.ints.Int2ObjectOpenHashMap
import it.unimi.dsi.fastutil.objects.Object2IntMap
import it.unimi.dsi.fastutil.objects.Object2IntOpenHashMap
import it.unimi.dsi.fastutil.objects.Object2LongMap
import it.unimi.dsi.fastutil.objects.Object2LongOpenHashMap
import it.unimi.dsi.fastutil.objects.Object2ObjectArrayMap
import it.unimi.dsi.fastutil.objects.Object2ObjectMap
import it.unimi.dsi.fastutil.objects.Object2ObjectOpenHashMap
import it.unimi.dsi.fastutil.objects.Object2ReferenceLinkedOpenHashMap
import it.unimi.dsi.fastutil.objects.Object2ReferenceMap
import it.unimi.dsi.fastutil.objects.ObjectArrayList
import it.unimi.dsi.fastutil.objects.ObjectLinkedOpenHashSet
import it.unimi.dsi.fastutil.objects.ObjectList
import it.unimi.dsi.fastutil.objects.ObjectOpenHashSet
import it.unimi.dsi.fastutil.objects.ObjectSet
import it.unimi.dsi.fastutil.objects.ReferenceLinkedOpenHashSet
import it.unimi.dsi.fastutil.objects.ReferenceSet
import net.minecraft.util.IntIdentityHashBiMap
import net.minecraft.util.NonNullList
import java.util.*

// region FastUtil: ObjectOpenHashSet

fun <E> openHashSetOf(): ObjectSet<E> = ObjectOpenHashSet()

fun <E> openHashSetOf(vararg elements: E): ObjectSet<E> = ObjectOpenHashSet(elements)

fun <E> Collection<E>.toOpenHashSet(): ObjectSet<E> = ObjectOpenHashSet(this)

fun <E> Iterator<E>.toOpenHashSet(): ObjectSet<E> = ObjectOpenHashSet(this)

// endregion

// region FastUtil: ObjectLinkedOpenHashSet

fun <E> openLinkedSetOf(): ObjectSet<E> = ObjectLinkedOpenHashSet()

fun <E> openLinkedSetOf(vararg elements: E): ObjectSet<E> = ObjectLinkedOpenHashSet(elements)

fun <E> Collection<E>.toOpenLinkedSet(): ObjectSet<E> = ObjectLinkedOpenHashSet(this)

fun <E> Iterator<E>.toOpenLinkedSet(): ObjectSet<E> = ObjectLinkedOpenHashSet(this)

// endregion

// region FastUtil: ReferenceLinkedOpenHashSet

fun <E> openRefLinkedSetOf(): ReferenceSet<E> = ReferenceLinkedOpenHashSet()

fun <E> openRefLinkedSetOf(vararg elements: E): ReferenceSet<E> = ReferenceLinkedOpenHashSet(elements)

fun <E> Collection<E>.toOpenRefLinkedSetOf(): ReferenceSet<E> = ReferenceLinkedOpenHashSet(this)

fun <E> Iterator<E>.toOpenRefLinkedSetOf(): ReferenceSet<E> = ReferenceLinkedOpenHashSet(this)

// endregion

// region Guava: ImmutableSet

fun <E> immutableSetOf(): ImmutableSet<E> = ImmutableSet.of<E>()

// endregion

// region FastUtil: ObjectList & ObjectArrayList

fun <E> openArrayListOf(): ObjectList<E> = ObjectArrayList()

fun <E> openArrayListOf(vararg elements: E): ObjectList<E> = ObjectArrayList(elements)

fun <E> Collection<E>.toOpenArrayList(): ObjectList<E> = ObjectArrayList(this)

fun <E> Iterator<E>.toOpenArrayList(): ObjectList<E> = ObjectArrayList(this)

// endregion

// region Minecraft: NonNullList

fun <E> nonnullListOf(): NonNullList<E> = NonNullList.create<E>()

fun <E> nonnullListOf(vararg elements: E): NonNullList<E> = NonNullList.create<E>().also {
    elements.forEach { element -> it.add(element) }
}

// endregion

// region Java: TreeMap

fun <K, V> treeMapOf(): TreeMap<K, V> = TreeMap()

fun <K, V> treeMapOf(comparator: Comparator<in K>): TreeMap<K, V> = TreeMap(comparator)

fun <K, V> treeMapOf(map: Map<K, V>): TreeMap<K, V> = TreeMap(map)

fun <K, V> treeMapOf(vararg pairs: Pair<K, V>): TreeMap<K, V> = TreeMap<K, V>().apply {
    pairs.forEach { put(it.first, it.second) }
}

fun <K, V> Map<K, V>.toTreeMap(): TreeMap<K, V> = treeMapOf(this)

// endregion

// region Guava: HashBiMap

fun <K, V> hashBiMapOf(): HashBiMap<K, V> = HashBiMap.create()

fun <K, V> hashBiMapOf(vararg pairs: Pair<K, V>): HashBiMap<K, V> = HashBiMap.create<K, V>().apply {
    pairs.forEach { put(it.first, it.second) }
}

fun <K, V> Map<K, V>.toBiMap(): HashBiMap<K, V> = HashBiMap.create<K, V>().apply {
    forEach { put(it.key, it.value) }
}

fun <K, V> Iterable<Pair<K, V>>.toBiMap(): HashBiMap<K, V> = HashBiMap.create<K, V>().apply {
    forEach { put(it.key, it.value) }
}

// endregion

// region Minecraft: IntIdentityHashBiMap

fun <K> intIdHashBiMapOf(initialCapacity: Int = Short.MAX_VALUE.toInt()): IntIdentityHashBiMap<K>
    = IntIdentityHashBiMap(initialCapacity)

fun <K> intIdHashBiMapOf(initialCapacity: Int = Short.MAX_VALUE.toInt(),
                         vararg pairs: Pair<K, Int>): IntIdentityHashBiMap<K>
    = IntIdentityHashBiMap<K>(initialCapacity).apply { pairs.forEach { put(it.first!!, it.second) } }

// endregion

// region Guava: HashBasedTable

fun <R, C, V> hashTableOf(): HashBasedTable<R, C, V> = HashBasedTable.create()

fun <R, C, V> hashTableOf(vararg triples: Triple<R, C, V>): HashBasedTable<R, C, V> = HashBasedTable.create<R, C, V>().apply {
    triples.forEach { put(it.first!!, it.second!!, it.third!!) }
}

fun <R, C, V> Triple<R, C, V>.toTable(): HashBasedTable<R, C, V> = HashBasedTable.create<R, C, V>().apply {
    put(first!!, second!!, third!!)
}

fun <R, C, V> Iterable<Triple<R, C, V>>.toTable(): HashBasedTable<R, C, V> = HashBasedTable.create<R, C, V>().apply {
    forEach { put(it.first!!, it.second!!, it.third!!) }
}

// endregion

// region Guava: ImmutableMap

fun <K, V> immutableMapOf(): ImmutableMap<K, V> = ImmutableMap.of()

fun <K, V> immutableMapOf(vararg pairs: Pair<K, V>): ImmutableMap<K, V>
    = ImmutableMap.builder<K, V>().apply {
          pairs.forEach { put(it.first!!, it.second!!) }
      }.build()

// endregion

// region FastUtil: Object2ObjectOpenHashMap

fun <K, V> openHashMapOf(): Object2ObjectMap<K, V> = Object2ObjectOpenHashMap()

fun <K, V> openHashMapOf(map: Map<K, V>): Object2ObjectMap<K, V> = Object2ObjectOpenHashMap(map)

fun <K, V> openHashMapOf(vararg pairs: Pair<K, V>): Object2ObjectMap<K, V> = Object2ObjectOpenHashMap<K, V>().apply {
    pairs.forEach { put(it.first, it.second) }
}

fun <K, V> Map<K, V>.toOpenHashMap(): Object2ObjectMap<K, V> = Object2ObjectOpenHashMap(this)

// endregion

// region FastUtil: Char2ObjectOpenHashMap

fun <V> char2ObjHashMapOf(): Char2ObjectMap<V> = Char2ObjectOpenHashMap()

fun <V> char2ObjHashMapOf(map: Map<Char, V>): Char2ObjectMap<V> = Char2ObjectOpenHashMap(map)

fun <V> char2ObjHashMapOf(vararg pairs: Pair<Char, V>): Char2ObjectMap<V> = Char2ObjectOpenHashMap<V>().apply {
    pairs.forEach { put(it.first, it.second) }
}

// endregion

// region FastUtil: Object2ObjectArrayMap

fun <K, V> openArrayMapOf(): Object2ObjectMap<K, V> = Object2ObjectArrayMap()

fun <K, V> openArrayMapOf(map: Map<K, V>): Object2ObjectMap<K, V> = Object2ObjectArrayMap(map)

fun <K, V> openArrayMapOf(vararg pairs: Pair<K, V>): Object2ObjectMap<K, V> = Object2ObjectArrayMap<K, V>().apply {
    pairs.forEach { put(it.first, it.second) }
}

fun <K, V> Map<K, V>.toOpenArrayMap(): Object2ObjectMap<K, V> = Object2ObjectArrayMap<K, V>(this)

// endregion

// region FastUtil: Object2ReferenceLinkedOpenHashMap

fun <K, V> openRefLinkedMapOf(): Object2ReferenceMap<K, V> = Object2ReferenceLinkedOpenHashMap()

fun <K, V> openRefLinkedMapOf(map: Map<K, V>): Object2ReferenceMap<K, V> = Object2ReferenceLinkedOpenHashMap(map)

fun <K, V> openRefLinkedMapOf(vararg pairs: Pair<K, V>): Object2ReferenceMap<K, V> = Object2ReferenceLinkedOpenHashMap<K, V>().apply {
    pairs.forEach { put(it.first, it.second) }
}

fun <K, V> Map<K, V>.toOpenRefLinkedMap(): Object2ReferenceMap<K, V> = Object2ReferenceLinkedOpenHashMap(this)

// endregion

// region FastUtil: Object2LongOpenHashMap

fun <K> obj2LongHashMapOf(): Object2LongMap<K> = Object2LongOpenHashMap()

fun <K> obj2LongHashMapOf(map: Map<K, Long>): Object2LongMap<K> = Object2LongOpenHashMap(map)

fun <K> obj2LongHashMapOf(vararg pairs: Pair<K, Long>): Object2LongMap<K> = Object2LongOpenHashMap<K>().apply {
    pairs.forEach { put(it.first, it.second) }
}

// endregion

// region FastUtil: Int2ObjectOpenHashMap

fun <V> intOpenHashMapOf(): Int2ObjectMap<V> = Int2ObjectOpenHashMap()

// endregion

// region FastUtil: Int2ByteOpenHashMap

fun int2ByteHashMapOf(): Int2ByteMap = Int2ByteOpenHashMap()

// endregion

// region FastUtil: Object2IntOpenHashMap

fun <K> obj2IntHashMapOf(): Object2IntMap<K> = Object2IntOpenHashMap()

fun <K> obj2IntHashMapOf(map: Map<K, Int>): Object2IntMap<K> = Object2IntOpenHashMap(map)

fun <K> obj2IntHashMapOf(vararg pairs: Pair<K, Int>): Object2IntMap<K> = Object2IntOpenHashMap<K>().apply {
    pairs.forEach { put(it.first, it.second) }
}

// endregion