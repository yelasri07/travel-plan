#!/bin/bash

# if [ "$#" -eq 0 ]; then
#     echo "$@"
# done

(
    ls -la
    docker compose up -d --build $@
)