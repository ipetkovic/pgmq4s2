package pgmq4s2

trait MonadThrow[F[_]] extends Monad[F] {
  def raiseError[A](e: Throwable): F[A]
  def handleErrorWith[A](fa: F[A])(f: Throwable => F[A]): F[A]
  def fromEither[A](e: Either[Throwable, A]): F[A] = e match {
    case Right(a) => pure(a)
    case Left(t)  => raiseError(t)
  }
}

object MonadThrow {
  def apply[F[_]](implicit F: MonadThrow[F]): MonadThrow[F] = F
}
