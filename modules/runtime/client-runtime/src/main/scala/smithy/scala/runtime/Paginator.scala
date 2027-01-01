package smithy.scala.runtime

/**
  * Pagination over `@paginated` operations: one page per call, until there is no next token.
  */
object Paginator {

  def pages[I, O, T](
      first: I,
      call: I => O,
      nextToken: O => Option[T],
      withToken: (I, T) => I
  ): Iterator[O] =
    Iterator.unfold(Option(first)) { next =>
      next.map { input =>
        val output = call(input)
        output -> nextToken(output).filter(nonEmpty).map(t => withToken(input, t))
      }
    }

  private def nonEmpty(token: Any): Boolean = token match {
    case s: String               => s.nonEmpty
    case m: collection.Map[?, ?] => m.nonEmpty
    case _                       => true
  }

}
