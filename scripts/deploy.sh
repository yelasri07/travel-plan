#!/bin/bash

# if [ "$#" -eq 0 ]; then
#     echo "$@"
# done

(
    cd ..
    ls -la
    docker compose up -d --build $@
)