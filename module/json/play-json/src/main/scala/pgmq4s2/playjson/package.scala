/*
 * Copyright (c) 2026 Matej Cerny
 * Copyright (c) 2026 Ivo Petkovic
 *
 * Permission is hereby granted, free of charge, to any person obtaining a copy of
 * this software and associated documentation files (the "Software"), to deal in
 * the Software without restriction, including without limitation the rights to
 * use, copy, modify, merge, publish, distribute, sublicense, and/or sell copies of
 * the Software, and to permit persons to whom the Software is furnished to do so,
 * subject to the following conditions:
 *
 * The above copyright notice and this permission notice shall be included in all
 * copies or substantial portions of the Software.
 *
 * THE SOFTWARE IS PROVIDED "AS IS", WITHOUT WARRANTY OF ANY KIND, EXPRESS OR
 * IMPLIED, INCLUDING BUT NOT LIMITED TO THE WARRANTIES OF MERCHANTABILITY, FITNESS
 * FOR A PARTICULAR PURPOSE AND NONINFRINGEMENT. IN NO EVENT SHALL THE AUTHORS OR
 * COPYRIGHT HOLDERS BE LIABLE FOR ANY CLAIM, DAMAGES OR OTHER LIABILITY, WHETHER
 * IN AN ACTION OF CONTRACT, TORT OR OTHERWISE, ARISING FROM, OUT OF OR IN
 * CONNECTION WITH THE SOFTWARE OR THE USE OR OTHER DEALINGS IN THE SOFTWARE.
 */

package pgmq4s2

import play.api.libs.json.{ Json, Reads => PlayReads, Writes => PlayWrites }

import scala.util.Try

package object playjson {

  implicit def pgmqEncoderFromPlayJson[A](implicit pw: PlayWrites[A]): PgmqEncoder[A] =
    PgmqEncoder.instance[A](a => Json.stringify(Json.toJson(a)(pw)))

  implicit def pgmqDecoderFromPlayJson[A](implicit pr: PlayReads[A]): PgmqDecoder[A] =
    PgmqDecoder.instance[A] { json =>
      Try(Json.parse(json)).toEither.flatMap { jsValue =>
        jsValue
          .validate[A](pr)
          .asEither
          .left
          .map { errors =>
            new RuntimeException(
              errors
                .flatMap { case (path, validationErrors) =>
                  validationErrors.map(e => s"$path: ${e.messages.mkString(", ")}")
                }
                .mkString("; ")
            )
          }
      }
    }

  implicit def pgmqCodecFromPlayJson[A](implicit pw: PlayWrites[A], pr: PlayReads[A]): PgmqCodec[A] =
    PgmqCodec.from(pgmqEncoderFromPlayJson[A], pgmqDecoderFromPlayJson[A])
}
